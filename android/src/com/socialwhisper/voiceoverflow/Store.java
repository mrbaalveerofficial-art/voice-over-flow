package com.socialwhisper.voiceoverflow;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** On-device data: accounts, owner control, premium, support, dictionary,
 *  projects, snippets, progress, audit. Server sync comes later. */
public final class Store {
    public static final String OWNER_EMAIL = new String(
            Base64.decode("bXJiYWFsdmVlcm9mZmljaWFsQGdtYWlsLmNvbQ==", Base64.DEFAULT), java.nio.charset.StandardCharsets.UTF_8);
    private final SharedPreferences p;
    public Store(Context c){ p = c.getSharedPreferences("vof_store", Context.MODE_PRIVATE); }
    public SharedPreferences prefs(){ return p; }

    // ---------- per-account isolation (v5.0: fresh account = empty) ----------
    /** Every user-data key is namespaced by signed-in email. New user = empty. */
    public static String accountKeyFor(String email, String key){
        String e = (email==null||email.trim().isEmpty()) ? "guest" : email.trim().toLowerCase(java.util.Locale.ROOT);
        return "acct:" + e + ":" + key;
    }
    public String ukey(String key){ return accountKeyFor(sessionEmail(), key); }
    static final String[] LEGACY_USER_KEYS = {"dictionary","projects","snippets","support",
            "prog_lines","prog_first","prog_vos","prog_streak","prog_last_day","assistant"};
    public boolean legacyUserKeysPresent(){
        for(String k: LEGACY_USER_KEYS) if(p.contains(k)) return true;
        return false;
    }
    /** Legacy un-namespaced data goes ONLY to the owner account, once, and the
     *  shared legacy keys are then DELETED so they can never be read again
     *  by any account (v6.0 root fix: v5.0 copied but left them behind). */
    public void migrateLegacyUserData(){
        if(!isOwner()) return; // wait for owner; never leak legacy data to a new user
        boolean already = p.getBoolean("legacy_migrated_v5", false);
        if(!already){
            String[] arrKeys={"dictionary","projects","snippets","support"};
            for(String k: arrKeys){
                String legacy=p.getString(k, null);
                if(legacy!=null && !p.contains(ukey(k)))
                    p.edit().putString(ukey(k), legacy).apply();
            }
            String[] intKeys={"prog_lines","prog_first","prog_vos","prog_streak"};
            for(String k: intKeys)
                if(p.contains(k) && !p.contains(ukey(k)))
                    p.edit().putInt(ukey(k), p.getInt(k,0)).apply();
            if(p.contains("prog_last_day") && !p.contains(ukey("prog_last_day")))
                p.edit().putString(ukey("prog_last_day"), p.getString("prog_last_day","")).apply();
        }
        // Always delete the shared legacy keys once the owner is here, even if
        // a previous version already migrated (v5.0 left them in place).
        SharedPreferences.Editor ed = p.edit();
        for(String k: LEGACY_USER_KEYS) ed.remove(k);
        ed.putBoolean("legacy_migrated_v5", true).apply();
        if(!already) audit("legacy_migrated", OWNER_EMAIL);
    }

    // ---------- hashing ----------
    public static String hashSecret(String secret, String saltB64){
        PBEKeySpec spec = null;
        try{
            byte[] salt = Base64.decode(saltB64, Base64.DEFAULT);
            spec = new PBEKeySpec(secret.toCharArray(), salt, 60000, 256);
            byte[] h = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return Base64.encodeToString(h, Base64.NO_WRAP);
        }catch(Exception e){
            try{
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                md.update(Base64.decode(saltB64, Base64.DEFAULT));
                return Base64.encodeToString(md.digest(secret.getBytes("UTF-8")), Base64.NO_WRAP);
            }catch(Exception e2){ return ""; }
        }finally{
            if(spec!=null) spec.clearPassword();
        }
    }
    public static String newSalt(){
        byte[] s = new byte[16]; new SecureRandom().nextBytes(s);
        return Base64.encodeToString(s, Base64.NO_WRAP);
    }
    public static boolean verifySecret(String secret, String salt, String expected){
        if(expected == null || expected.isEmpty() || salt == null || salt.isEmpty()) return false;
        String got = hashSecret(secret, salt);
        return MessageDigest.isEqual(
                got.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                expected.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    // ---------- json helpers ----------
    private JSONArray arr(String key){
        try{ return new JSONArray(p.getString(key, "[]")); }catch(Exception e){ return new JSONArray(); }
    }
    private void putArr(String key, JSONArray a){ p.edit().putString(key, a.toString()).apply(); }
    private JSONObject obj(String key){
        try{ return new JSONObject(p.getString(key, "{}")); }catch(Exception e){ return new JSONObject(); }
    }
    private void putObj(String key, JSONObject o){ p.edit().putString(key, o.toString()).apply(); }

    // ---------- accounts / session ----------
    public JSONArray users(){ return arr("users"); }
    public JSONObject findUser(String email){
        if(email==null) return null;
        JSONArray u = users();
        for(int i=0;i<u.length();i++){
            JSONObject o = u.optJSONObject(i);
            if(o!=null && email.equalsIgnoreCase(o.optString("email"))) return o;
        }
        return null;
    }
    public void saveUser(JSONObject user){
        JSONArray u = users(); boolean replaced=false;
        for(int i=0;i<u.length();i++){
            JSONObject o=u.optJSONObject(i);
            if(o!=null && user.optString("email").equalsIgnoreCase(o.optString("email"))){
                try{ u.put(i,user); }catch(Exception ignored){}
                replaced=true; break;
            }
        }
        if(!replaced) u.put(user);
        putArr("users", u);
    }
    /** returns null on success, error message (Hindi) otherwise */
    public String signUpEmail(String name, String email, String password){
        if(email==null) return "सही ईमेल लिखो।";
        if(password==null) password="";
        email = email.trim().toLowerCase(java.util.Locale.ROOT);
        if(!email.contains("@") || !email.contains(".") || email.length()<5) return "सही ईमेल लिखो।";
        // Never allow unverified local email signup to claim the founder's owner email.
        if(OWNER_EMAIL.equalsIgnoreCase(email))
            return "ये अकाउंट सिर्फ़ Google साइन-इन से खुलेगा।";
        if(password.length() < 6) return "पासवर्ड कम से कम छह अक्षर का रखो।";
        if(findUser(email)!=null) return "इस ईमेल का अकाउंट पहले से है। साइन इन करो।";
        if(!signupsOn()) return "अभी नए अकाउंट बंद हैं।";
        try{
            JSONObject u=new JSONObject();
            String safeName = name==null?"":name.trim();
            u.put("name", safeName.isEmpty()? email.split("@")[0] : safeName);
            u.put("email", email); u.put("provider","email");
            String salt=newSalt(); u.put("salt",salt);
            u.put("hash", hashSecret(password, salt));
            u.put("created", System.currentTimeMillis());
            u.put("disabled", false);
            saveUser(u); setSession(email);
            audit("signup", email);
            return null;
        }catch(Exception e){ return "अकाउंट नहीं बना। फिर से कोशिश करो।"; }
    }
    public String signInEmail(String email, String password){
        if(email==null) return "सही ईमेल लिखो।";
        if(password==null) password="";
        email=email.trim().toLowerCase(java.util.Locale.ROOT);
        JSONObject u=findUser(email);
        if(u==null) return "इस ईमेल का अकाउंट नहीं मिला। पहले अकाउंट बनाओ।";
        if(u.optBoolean("disabled")) return "ये अकाउंट बंद किया गया है। सपोर्ट से बात करो।";
        if(OWNER_EMAIL.equalsIgnoreCase(email) || !"email".equals(u.optString("provider")))
            return "ये अकाउंट Google से बना है। Google वाला बटन दबाओ।";
        if(!verifySecret(password, u.optString("salt"), u.optString("hash")))
            return "पासवर्ड गलत है। फिर से लिखो।";
        setSession(email); return null;
    }
    /** Returns null on success, Hindi error message if disabled or invalid. */
    public String signInGoogle(String name, String email, String picture){
        if(email==null || email.trim().isEmpty()) return "सही ईमेल नहीं मिला।";
        email=email.trim().toLowerCase(java.util.Locale.ROOT);
        JSONObject u=findUser(email);
        if(u!=null && u.optBoolean("disabled")){
            return "ये अकाउंट बंद किया गया है। सपोर्ट से बात करो।";
        }
        if(u==null){
            if(!signupsOn() && !OWNER_EMAIL.equalsIgnoreCase(email))
                return "अभी नए अकाउंट बंद हैं।";
            u=new JSONObject();
            try{
                u.put("name", name==null||name.isEmpty()? email.split("@")[0]:name);
                u.put("email",email); u.put("provider","google");
                u.put("picture", picture==null?"":picture);
                u.put("created", System.currentTimeMillis()); u.put("disabled",false);
            }catch(Exception ignored){}
            saveUser(u); audit("signup_google", email);
        }else{
            try{
                if(!u.has("profileUpdated") && name!=null && !name.isEmpty()) u.put("name", name);
                if(picture!=null && !picture.isEmpty()) u.put("picture", picture);
                saveUser(u);
            }catch(Exception ignored){}
        }
        setSession(email);
        return null;
    }
    public boolean applyProfile(String email, JSONObject profile) {
        if (profile == null || !sessionEmail().equalsIgnoreCase(email)) return false;
        JSONObject user = currentUser();
        if (user == null || profile.optLong("updated") <= user.optLong("profileUpdated")) return false;
        String name = profile.optString("name","").trim();
        if (name.isEmpty() || name.length()>60) return false;
        try {
            user.put("name",name).put("avatar",profile.optString("avatar",""))
                .put("profileUpdated",profile.getLong("updated"));
            saveUser(user);
            return true;
        } catch (Exception invalid) { return false; }
    }
    public void setSession(String email){
        String norm = email==null?"":email.trim().toLowerCase(java.util.Locale.ROOT);
        p.edit().putString("session_email", norm).apply();
    }
    public String sessionEmail(){ return p.getString("session_email",""); }
    public void signOut(){
        p.edit().remove("session_email").apply();
        clearServerEntitlement();
        clearServerManager();
    }
    public JSONObject currentUser(){
        String e=sessionEmail(); return e.isEmpty()? null : findUser(e);
    }
    public boolean isOwner(){
        if (!OWNER_EMAIL.equalsIgnoreCase(sessionEmail())) return false;
        JSONObject user = currentUser();
        return user != null && !user.optBoolean("disabled") && "google".equals(user.optString("provider"));
    }
    public boolean isManager(){
        String e=sessionEmail(); if(e.isEmpty()) return false;
        String entEm=p.getString("server_ent_email","");
        if(!entEm.isEmpty() && e.equalsIgnoreCase(entEm)){
            String r=p.getString("server_ent_role","user");
            return "manager".equals(r) || "admin".equals(r);
        }
        return false;
    }
    public boolean isAdmin(){
        if(isOwner()) return false;
        String e=sessionEmail(); if(e.isEmpty()) return false;
        if(!e.equalsIgnoreCase(p.getString("server_ent_email",""))) return false;
        return "admin".equals(p.getString("server_ent_role","user"));
    }
    public boolean isServerStaff(){ return isOwner() || isAdmin() || isManager(); }
    public String serverRole(){
        if(isOwner()) return "owner";
        String e=sessionEmail();
        if(!e.isEmpty() && e.equalsIgnoreCase(p.getString("server_ent_email",""))){
            return p.getString("server_ent_role","user");
        }
        return isManager() ? "manager" : "user";
    }
    public List<String> serverPermissions(){
        List<String> out=new ArrayList<>();
        String e=sessionEmail();
        if(e.isEmpty() || !e.equalsIgnoreCase(p.getString("server_ent_email",""))) return out;
        try{
            JSONArray a=new JSONArray(p.getString("server_ent_perms","[]"));
            for(int i=0;i<a.length();i++){
                String s=a.optString(i,"").trim();
                if(!s.isEmpty() && !out.contains(s)) out.add(s);
            }
        }catch(Exception ignored){}
        return out;
    }
    public boolean hasPermission(String perm){
        if(isOwner()) return true;
        if(perm==null || perm.isEmpty()) return false;
        String e=sessionEmail();
        if(e.isEmpty()) return false;
        if(e.equalsIgnoreCase(p.getString("server_ent_email",""))){
            String r=p.getString("server_ent_role","user");
            if("user".equals(r)) return false;
            if("admin".equals(r) && "manage_staff".equals(perm)) return true;
            return serverPermissions().contains(perm);
        }
        return false;
    }
    public int maxPremiumMonths(){
        if(isOwner()) return 12;
        String e=sessionEmail();
        if(!e.isEmpty() && e.equalsIgnoreCase(p.getString("server_ent_email",""))){
            int m=p.getInt("server_ent_max_months", 0);
            if(m==1 || m==3 || m==6 || m==12) return m;
            return hasPermission("premium_grant") ? 12 : 0;
        }
        return isManager() ? 12 : 0;
    }
    public void setServerEntitlement(String email, String role, List<String> perms,
                                     int maxMonths, boolean premium, long premiumUntil,
                                     String token, long expMs){
        String norm=email==null?"":email.trim().toLowerCase(java.util.Locale.ROOT);
        if(norm.isEmpty()) return;
        String safeRole = ("owner".equals(role) || "admin".equals(role) || "manager".equals(role)) ? role : "user";
        JSONArray pa = new JSONArray();
        if(perms!=null){ for(String s: perms){ if(s!=null && !s.trim().isEmpty()) pa.put(s.trim()); } }
        int safeMo = (maxMonths==1 || maxMonths==3 || maxMonths==6 || maxMonths==12) ? maxMonths : 0;
        p.edit()
                .putString("server_ent_email", norm)
                .putString("server_ent_role", safeRole)
                .putString("server_ent_perms", pa.toString())
                .putInt("server_ent_max_months", safeMo)
                .putBoolean("server_ent_premium", premium)
                .putLong("server_ent_premium_until", premiumUntil)
                .putString("server_ent_token", token==null?"":token)
                .putLong("server_ent_exp_ms", expMs)
                .putLong("server_ent_at", System.currentTimeMillis())
                .putBoolean("server_premium", premium)
                .putString("server_manager_email", norm)
                .putBoolean("server_manager_ok", "manager".equals(safeRole) || "admin".equals(safeRole))
                .putLong("server_manager_at", System.currentTimeMillis())
                .apply();
    }
    public void clearServerEntitlement(){
        p.edit()
                .remove("server_ent_email")
                .remove("server_ent_role")
                .remove("server_ent_perms")
                .remove("server_ent_max_months")
                .remove("server_ent_premium")
                .remove("server_ent_premium_until")
                .remove("server_ent_token")
                .remove("server_ent_exp_ms")
                .remove("server_ent_at")
                .remove("server_premium")
                .apply();
    }
    public String serverEntitlementToken(){ return p.getString("server_ent_token",""); }
    public long serverEntitlementExpMs(){ return p.getLong("server_ent_exp_ms", 0L); }
    public boolean serverEntitlementStale(){
        String e=sessionEmail();
        if(e.isEmpty() || !e.equalsIgnoreCase(p.getString("server_ent_email",""))) return true;
        long exp=p.getLong("server_ent_exp_ms", 0L);
        if(exp>0 && System.currentTimeMillis() > exp) return true;
        return System.currentTimeMillis() - p.getLong("server_ent_at", 0L) > 240000L;
    }
    public boolean serverPremiumActive(){
        String e=sessionEmail();
        if(e.isEmpty() || !e.equalsIgnoreCase(p.getString("server_ent_email",""))) return false;
        if(!p.getBoolean("server_ent_premium", false)) return false;
        long until=p.getLong("server_ent_premium_until", 0L);
        return until == -1L || until > System.currentTimeMillis();
    }
    public void setServerManager(String email, boolean ok){
        String norm=email==null?"":email.trim().toLowerCase(java.util.Locale.ROOT);
        if(norm.isEmpty()) return;
        p.edit().putString("server_manager_email", norm)
                .putBoolean("server_manager_ok", ok)
                .putLong("server_manager_at", System.currentTimeMillis()).apply();
        if(!ok) removeManager(norm);
    }
    public void clearServerManager(){
        p.edit().remove("server_manager_email").remove("server_manager_ok").remove("server_manager_at").apply();
    }
    public boolean serverManagerChecked(){
        String e=sessionEmail();
        return !e.isEmpty() && e.equalsIgnoreCase(p.getString("server_manager_email",""));
    }

    // ---------- owner settings ----------
    public void applyServiceSettings(boolean maintenance, boolean signups) {
        p.edit().putBoolean("maintenance",maintenance).putBoolean("signups_on",signups).apply();
    }
    public boolean maintenance(){ return p.getBoolean("maintenance", false); }
    public void setMaintenance(boolean v){ p.edit().putBoolean("maintenance",v).apply(); audit("maintenance", ""+v); }
    public boolean signupsOn(){ return p.getBoolean("signups_on", true); }
    public void setSignupsOn(boolean v){ p.edit().putBoolean("signups_on",v).apply(); audit("signups", ""+v); }
    public boolean adsOn(){ return p.getBoolean("ads_on", true); } // ads on by default (founder can turn off)
    public void setAdsOn(boolean v){ p.edit().putBoolean("ads_on",v).apply(); audit("ads", ""+v); }
    public String adsPublisher(){ return p.getString("ads_publisher",""); }
    public String adsSlot(){ return p.getString("ads_slot",""); }
    public void setAdsIds(String pub,String slot){
        p.edit().putString("ads_publisher",pub.trim()).putString("ads_slot",slot.trim()).apply();
        audit("ads_ids","updated");
    }

    // owner PIN
    public boolean pinSet(){ return p.contains("pin_hash"); }
    public void setPin(String pin){
        String salt=newSalt();
        p.edit().putString("pin_salt",salt).putString("pin_hash",hashSecret(pin,salt))
                .putInt("pin_fails",0).remove("pin_lock_until").apply();
        audit("pin_set","owner");
    }
    public long pinLockRemainingMs(){
        return Math.max(0, p.getLong("pin_lock_until",0)-System.currentTimeMillis());
    }
    public int pinAttemptsLeft(){
        if(pinLockRemainingMs()>0) return 0;
        return Math.max(0, 5 - p.getInt("pin_fails",0));
    }
    public boolean verifyPin(String pin){
        if(pinLockRemainingMs()>0) return false;
        boolean ok = verifySecret(pin, p.getString("pin_salt",""), p.getString("pin_hash",""));
        if(ok){ p.edit().putInt("pin_fails",0).remove("pin_lock_until").apply(); }
        else{
            int fails=p.getInt("pin_fails",0)+1;
            long lockMs = fails>=5 ? Math.min(6L*3600*1000, 5L*60*1000*(1L<<Math.min(6,fails-5))) : 0;
            p.edit().putInt("pin_fails",fails)
                    .putLong("pin_lock_until", System.currentTimeMillis()+lockMs).apply();
            audit("pin_fail","fails="+fails);
        }
        return ok;
    }
    public void clearPin(){ p.edit().remove("pin_hash").remove("pin_salt")
            .putInt("pin_fails",0).remove("pin_lock_until").apply(); audit("pin_reset","owner"); }

    // managers
    public List<String> managers(){
        List<String> out=new ArrayList<>(); JSONArray m=arr("managers");
        for(int i=0;i<m.length();i++) out.add(m.optString(i));
        return out;
    }
    public void replaceManagers(List<String> emails){
        JSONArray out=new JSONArray();
        if(emails!=null){
            java.util.LinkedHashSet<String> seen=new java.util.LinkedHashSet<>();
            for(String em: emails){
                if(em==null) continue;
                String norm=em.trim().toLowerCase(java.util.Locale.ROOT);
                if(norm.isEmpty() || OWNER_EMAIL.equalsIgnoreCase(norm)) continue;
                if(seen.add(norm)) out.put(norm);
            }
        }
        putArr("managers", out);
        audit("managers_sync", "count=" + out.length());
    }
    public void addManager(String email){
        email=email.trim().toLowerCase(java.util.Locale.ROOT);
        if(email.isEmpty() || OWNER_EMAIL.equalsIgnoreCase(email)) return;
        JSONArray m=arr("managers");
        for(int i=0;i<m.length();i++) if(email.equalsIgnoreCase(m.optString(i))) return;
        m.put(email); putArr("managers",m); audit("manager_add",email);
    }
    public void removeManager(String email){
        JSONArray m=arr("managers"), out=new JSONArray();
        for(int i=0;i<m.length();i++) if(!email.equalsIgnoreCase(m.optString(i))) out.put(m.optString(i));
        putArr("managers",out); audit("manager_remove",email);
    }

    // premium: email -> expiry millis (Long.MAX_VALUE = lifetime)
    public void activatePremium(String email, int months, boolean lifetime){
        email=email.trim().toLowerCase(java.util.Locale.ROOT);
        JSONObject prem=obj("premium");
        long now=System.currentTimeMillis();
        long cur=prem.optLong(email,0);
        long base=Math.max(now,cur);
        long exp = lifetime? Long.MAX_VALUE : base + months*30L*24*3600*1000;
        try{ prem.put(email,exp); }catch(Exception ignored){}
        putObj("premium",prem);
        audit("premium", email+" "+(lifetime?"lifetime":months+"mo"));
    }
    public void revokePremium(String email){
        if(email==null) return;
        email=email.trim().toLowerCase(java.util.Locale.ROOT);
        JSONObject prem=obj("premium");
        prem.remove(email);
        putObj("premium",prem);
        audit("premium_revoke", email);
    }
    public boolean isPremium(String email){
        if(email==null||email.isEmpty()) return false;
        String norm=email.trim().toLowerCase(java.util.Locale.ROOT);
        if(norm.equalsIgnoreCase(p.getString("server_ent_email",""))){
            return serverPremiumActive();
        }
        return obj("premium").optLong(norm,0) > System.currentTimeMillis();
    }
    public String premiumLabel(String email){
        String norm=email==null?"":email.trim().toLowerCase(java.util.Locale.ROOT);
        if(!norm.isEmpty() && norm.equalsIgnoreCase(p.getString("server_ent_email",""))){
            if(!p.getBoolean("server_ent_premium", false)) return "Free";
            long until=p.getLong("server_ent_premium_until", 0L);
            if(until==-1L) return "Premium Lifetime";
            if(until<=System.currentTimeMillis()) return "Free";
            long days=(until-System.currentTimeMillis())/(24L*3600*1000);
            return "Premium ("+days+" दिन बाकी)";
        }
        long exp=obj("premium").optLong(norm,0);
        if(exp<=System.currentTimeMillis()) return "Free";
        if(exp==Long.MAX_VALUE) return "Premium Lifetime";
        long days=(exp-System.currentTimeMillis())/(24L*3600*1000);
        return "Premium ("+days+" दिन बाकी)";
    }

    // users admin
    public void setUserDisabled(String email, boolean disabled){
        JSONObject u=findUser(email); if(u==null) return;
        try{ u.put("disabled",disabled); }catch(Exception ignored){}
        saveUser(u); audit(disabled?"user_disable":"user_enable", email);
        if(disabled && email.equalsIgnoreCase(sessionEmail())) signOut();
    }

    // ---------- support (isolated per-user threads) ----------
    public List<String> supportUserEmails(){
        List<String> out=new ArrayList<>();
        if(!isOwner() && !isManager()) return out;
        for(String k: p.getAll().keySet()){
            if(k.startsWith("acct:") && k.endsWith(":support")){
                out.add(k.substring(5, k.length()-":support".length()));
            }
        }
        java.util.Collections.sort(out);
        return out;
    }
    public JSONArray supportThread(String userEmail){
        if(userEmail==null||userEmail.trim().isEmpty()) return arr(ukey("support"));
        if(!isOwner() && !isManager() && !userEmail.equalsIgnoreCase(sessionEmail()))
            return arr(ukey("support"));
        return arr(accountKeyFor(userEmail, "support"));
    }
    /** Always returns ONLY the signed-in account's own support thread. */
    public JSONArray mySupportMessages(){
        return arr(ukey("support"));
    }
    public JSONArray supportMessages(){
        if(isOwner() || isManager()){
            JSONArray out=new JSONArray();
            List<String> keys=new ArrayList<>();
            for(String k: p.getAll().keySet())
                if(k.startsWith("acct:") && k.endsWith(":support")) keys.add(k);
            java.util.Collections.sort(keys);
            for(String k: keys){
                JSONArray a=arr(k);
                String owner=k.substring(5, k.length()-":support".length());
                for(int i=0;i<a.length();i++){
                    JSONObject m=a.optJSONObject(i);
                    if(m!=null){
                        try{
                            JSONObject copy=new JSONObject(m.toString());
                            if(!copy.has("thread")) copy.put("thread", owner);
                            out.put(copy);
                        }catch(Exception ignored){}
                    }
                }
            }
            return out;
        }
        return arr(ukey("support"));
    }
    public void addSupportTo(String targetEmail, String from, String text, boolean fromTeam){
        addSupportTo(targetEmail, from, text, fromTeam, "", "");
    }
    public void addSupportTo(String targetEmail, String from, String text, boolean fromTeam,
                             String category, String screenshotB64){
        String key = (targetEmail==null || targetEmail.trim().isEmpty())
                ? ukey("support") : accountKeyFor(targetEmail, "support");
        if(!isOwner() && !isManager()) key = ukey("support");
        JSONArray s=arr(key);
        try{
            JSONObject m=new JSONObject();
            m.put("from",from); m.put("text",text); m.put("team",fromTeam);
            if(category!=null && !category.trim().isEmpty()) m.put("category", category.trim());
            if(screenshotB64!=null && !screenshotB64.isEmpty()) m.put("screenshot_b64", screenshotB64);
            m.put("at",System.currentTimeMillis());
            s.put(m);
        }catch(Exception ignored){}
        putArr(key,s);
    }
    public void addSupport(String from, String text, boolean fromTeam){
        // Scoped to current session's own thread by default (prevents misrouted replies).
        addSupportTo(sessionEmail(), from, text, fromTeam, "", "");
    }
    public void addSupportFeedback(String from, String text, String category, String screenshotB64){
        addSupportTo(sessionEmail(), from, text, false, category, screenshotB64);
    }
    /** Merge a server support message into targetEmail's thread without duplicates. */
    public boolean mergeSupportMessage(String targetEmail, String serverId, String from,
                                       String text, boolean fromTeam){
        return mergeSupportMessage(targetEmail, serverId, from, text, fromTeam, "", "");
    }
    public boolean mergeSupportMessage(String targetEmail, String serverId, String from,
                                       String text, boolean fromTeam,
                                       String category, String screenshotB64){
        if(targetEmail==null || targetEmail.trim().isEmpty() || text==null || text.trim().isEmpty())
            return false;
        String key = accountKeyFor(targetEmail, "support");
        if(!isOwner() && !isManager() && !targetEmail.equalsIgnoreCase(sessionEmail())) return false;
        JSONArray s = arr(key);
        for(int i=0;i<s.length();i++){
            JSONObject ex = s.optJSONObject(i);
            if(ex==null) continue;
            if(serverId!=null && !serverId.isEmpty() && serverId.equals(ex.optString("sid","")))
                return false;
            if(ex.optBoolean("team",false)==fromTeam
                    && text.trim().equals(ex.optString("text","").trim())
                    && (from==null || from.equalsIgnoreCase(ex.optString("from",""))))
                return false;
        }
        try{
            JSONObject m = new JSONObject();
            if(serverId!=null && !serverId.isEmpty()) m.put("sid", serverId);
            m.put("from", from==null?"":from);
            m.put("text", text.trim());
            m.put("team", fromTeam);
            if(category!=null && !category.trim().isEmpty()) m.put("category", category.trim());
            if(screenshotB64!=null && !screenshotB64.isEmpty()) m.put("screenshot_b64", screenshotB64);
            m.put("at", System.currentTimeMillis());
            s.put(m);
        }catch(Exception ignored){}
        putArr(key, s);
        return true;
    }

    // ---------- dictionary ----------
    public JSONArray dictionary(){ return arr(ukey("dictionary")); }
    public void addDictionary(String word, String heardAs){
        if (word == null || heardAs == null) return;
        String w = word.trim(), h = heardAs.trim();
        if (w.isEmpty() || h.isEmpty()) return;
        JSONArray d=arr(ukey("dictionary"));
        for (int i = 0; i < d.length(); i++) {
            JSONObject ex = d.optJSONObject(i);
            if (ex != null && w.equalsIgnoreCase(ex.optString("word", "").trim())
                    && h.equalsIgnoreCase(ex.optString("heard", "").trim())) return;
        }
        try{
            JSONObject o=new JSONObject(); o.put("word",w); o.put("heard",h);
            d.put(o);
        }catch(Exception ignored){}
        putArr(ukey("dictionary"),d);
    }
    public void deleteDictionary(int idx){
        JSONArray d=arr(ukey("dictionary")), out=new JSONArray();
        for(int i=0;i<d.length();i++) if(i!=idx) out.put(d.optJSONObject(i));
        putArr(ukey("dictionary"),out); // v6.0: was un-namespaced legacy key
    }

    // ---------- projects / snippets ----------
    public JSONArray projects(){ return arr(ukey("projects")); }
    public void saveProject(String title, String script){
        JSONArray a=arr(ukey("projects"));
        try{
            JSONObject o=new JSONObject();
            o.put("title",title); o.put("script",script); o.put("at",System.currentTimeMillis());
            a.put(o);
        }catch(Exception ignored){}
        putArr(ukey("projects"),a);
    }
    public void deleteProject(int idx){
        JSONArray a=arr(ukey("projects")), out=new JSONArray();
        for(int i=0;i<a.length();i++) if(i!=idx) out.put(a.optJSONObject(i));
        putArr(ukey("projects"),out); // v6.0: was un-namespaced legacy key
    }
    public JSONArray snippets(){
        // Fresh account = empty. No default snippets are seeded for anyone.
        return arr(ukey("snippets"));
    }
    public void addSnippet(String title,String text){
        JSONArray a=snippets();
        try{ JSONObject o=new JSONObject(); o.put("title",title); o.put("text",text); a.put(o); }
        catch(Exception ignored){}
        putArr(ukey("snippets"),a);
    }
    public void deleteSnippet(int idx){
        JSONArray a=snippets(), out=new JSONArray();
        for(int i=0;i<a.length();i++) if(i!=idx) out.put(a.optJSONObject(i));
        putArr(ukey("snippets"),out);
    }

    // ---------- AI assistant chat (per account) ----------
    public JSONArray assistantMessages(){ return arr(ukey("assistant")); }
    public void addAssistant(String role, String text){
        JSONArray a=arr(ukey("assistant"));
        try{
            JSONObject m=new JSONObject();
            m.put("role",role); m.put("text",text); m.put("at",System.currentTimeMillis());
            a.put(m);
            while(a.length()>100) a.remove(0);
        }catch(Exception ignored){}
        putArr(ukey("assistant"),a);
    }
    public void clearAssistant(){ p.edit().remove(ukey("assistant")).apply(); }

    // ---------- progress ----------
    public void recordLineResult(boolean firstTryPass){
        int lines=p.getInt(ukey("prog_lines"),0)+1;
        int first=p.getInt(ukey("prog_first"),0)+(firstTryPass?1:0);
        java.text.SimpleDateFormat sdf=new java.text.SimpleDateFormat("yyyyMMdd",java.util.Locale.US);
        java.util.Calendar cal=java.util.Calendar.getInstance();
        String today=sdf.format(cal.getTime());
        cal.add(java.util.Calendar.DAY_OF_YEAR, -1);
        String yesterday=sdf.format(cal.getTime());
        String last=p.getString(ukey("prog_last_day"),"");
        int streak=p.getInt(ukey("prog_streak"),0);
        if(!today.equals(last)){
            // Only continue streak if yesterday was active; reset to 1 if a day was missed.
            streak = yesterday.equals(last) ? (streak + 1) : 1;
        }
        p.edit().putInt(ukey("prog_lines"),lines).putInt(ukey("prog_first"),first)
                .putInt(ukey("prog_streak"),streak).putString(ukey("prog_last_day"),today).apply();
    }
    public void recordVoiceoverDone(){
        p.edit().putInt(ukey("prog_vos"), p.getInt(ukey("prog_vos"),0)+1).apply();
    }
    public int progLines(){ return p.getInt(ukey("prog_lines"),0); }
    public int progFirst(){ return p.getInt(ukey("prog_first"),0); }
    public int progVos(){ return p.getInt(ukey("prog_vos"),0); }
    public int progStreak(){ return p.getInt(ukey("prog_streak"),0); }

    // ---------- audit ----------
    public void audit(String action, String detail){
        JSONArray a=arr("audit");
        try{
            JSONObject o=new JSONObject();
            o.put("action",action); o.put("detail",detail);
            o.put("by",sessionEmail()); o.put("at",System.currentTimeMillis());
            a.put(o);
            while(a.length()>200) a.remove(0);
        }catch(Exception ignored){}
        putArr("audit",a);
    }
    public JSONArray auditLog(){ return arr("audit"); }
}
