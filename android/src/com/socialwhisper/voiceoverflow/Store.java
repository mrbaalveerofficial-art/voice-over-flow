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
        String e = (email==null||email.trim().isEmpty()) ? "guest" : email.trim().toLowerCase();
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
        try{
            byte[] salt = Base64.decode(saltB64, Base64.DEFAULT);
            PBEKeySpec spec = new PBEKeySpec(secret.toCharArray(), salt, 60000, 256);
            byte[] h = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return Base64.encodeToString(h, Base64.NO_WRAP);
        }catch(Exception e){
            try{
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                md.update(Base64.decode(saltB64, Base64.DEFAULT));
                return Base64.encodeToString(md.digest(secret.getBytes("UTF-8")), Base64.NO_WRAP);
            }catch(Exception e2){ return ""; }
        }
    }
    public static String newSalt(){
        byte[] s = new byte[16]; new SecureRandom().nextBytes(s);
        return Base64.encodeToString(s, Base64.NO_WRAP);
    }
    public static boolean verifySecret(String secret, String salt, String expected){
        return expected != null && expected.equals(hashSecret(secret, salt));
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
        email = email.trim().toLowerCase();
        if(!email.contains("@") || !email.contains(".")) return "सही ईमेल लिखो।";
        if(password.length() < 6) return "पासवर्ड कम से कम छह अक्षर का रखो।";
        if(findUser(email)!=null) return "इस ईमेल का अकाउंट पहले से है। साइन इन करो।";
        if(!signupsOn() && !email.equals(OWNER_EMAIL)) return "अभी नए अकाउंट बंद हैं।";
        try{
            JSONObject u=new JSONObject();
            u.put("name", name.trim().isEmpty()? email.split("@")[0] : name.trim());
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
        email=email.trim().toLowerCase();
        JSONObject u=findUser(email);
        if(u==null) return "इस ईमेल का अकाउंट नहीं मिला। पहले अकाउंट बनाओ।";
        if(u.optBoolean("disabled")) return "ये अकाउंट बंद किया गया है। सपोर्ट से बात करो।";
        if(!"email".equals(u.optString("provider")))
            return "ये अकाउंट Google से बना है। Google वाला बटन दबाओ।";
        if(!verifySecret(password, u.optString("salt"), u.optString("hash")))
            return "पासवर्ड गलत है। फिर से लिखो।";
        setSession(email); return null;
    }
    public void signInGoogle(String name, String email, String picture){
        email=email.trim().toLowerCase();
        JSONObject u=findUser(email);
        if(u==null){
            u=new JSONObject();
            try{
                u.put("name", name==null||name.isEmpty()? email.split("@")[0]:name);
                u.put("email",email); u.put("provider","google");
                u.put("picture", picture==null?"":picture);
                u.put("created", System.currentTimeMillis()); u.put("disabled",false);
            }catch(Exception ignored){}
            saveUser(u); audit("signup_google", email);
        }
        setSession(email);
    }
    public void setSession(String email){ p.edit().putString("session_email", email).apply(); }
    public String sessionEmail(){ return p.getString("session_email",""); }
    public void signOut(){ p.edit().remove("session_email").apply(); }
    public JSONObject currentUser(){
        String e=sessionEmail(); return e.isEmpty()? null : findUser(e);
    }
    public boolean isOwner(){ return OWNER_EMAIL.equalsIgnoreCase(sessionEmail()); }
    public boolean isManager(){
        String e=sessionEmail(); if(e.isEmpty()) return false;
        JSONArray m=arr("managers");
        for(int i=0;i<m.length();i++) if(e.equalsIgnoreCase(m.optString(i))) return true;
        return false;
    }

    // ---------- owner settings ----------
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
    public boolean verifyPin(String pin){
        if(pinLockRemainingMs()>0) return false;
        boolean ok = verifySecret(pin, p.getString("pin_salt",""), p.getString("pin_hash",""));
        if(ok){ p.edit().putInt("pin_fails",0).apply(); }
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
    public void addManager(String email){
        email=email.trim().toLowerCase(); if(email.isEmpty()) return;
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
        email=email.trim().toLowerCase();
        JSONObject prem=obj("premium");
        long now=System.currentTimeMillis();
        long cur=prem.optLong(email,0);
        long base=Math.max(now,cur);
        long exp = lifetime? Long.MAX_VALUE : base + months*30L*24*3600*1000;
        try{ prem.put(email,exp); }catch(Exception ignored){}
        putObj("premium",prem);
        audit("premium", email+" "+(lifetime?"lifetime":months+"mo"));
    }
    public boolean isPremium(String email){
        if(email==null||email.isEmpty()) return false;
        return obj("premium").optLong(email.toLowerCase(),0) > System.currentTimeMillis();
    }
    public String premiumLabel(String email){
        long exp=obj("premium").optLong(email==null?"":email.toLowerCase(),0);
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
    }

    // ---------- support ----------
    public JSONArray supportMessages(){
        if(isOwner() || isManager()){
            JSONArray out=new JSONArray();
            java.util.List<String> keys=new ArrayList<>();
            for(String k: p.getAll().keySet())
                if(k.startsWith("acct:") && k.endsWith(":support")) keys.add(k);
            java.util.Collections.sort(keys);
            for(String k: keys){
                JSONArray a=arr(k);
                for(int i=0;i<a.length();i++) out.put(a.optJSONObject(i));
            }
            return out;
        }
        return arr(ukey("support"));
    }
    public void addSupport(String from, String text, boolean fromTeam){
        // Team reply from owner/manager goes to the latest user who wrote in,
        // so it lands in that user's own account, not the owner's.
        String targetKey = ukey("support");
        if(fromTeam && (isOwner() || isManager())){
            String latestUser=null; long latestAt=-1;
            for(String k: p.getAll().keySet()){
                if(!k.startsWith("acct:") || !k.endsWith(":support")) continue;
                JSONArray a=arr(k);
                for(int i=0;i<a.length();i++){
                    JSONObject m=a.optJSONObject(i);
                    if(m!=null && !m.optBoolean("team") && m.optLong("at",0)>latestAt){
                        latestAt=m.optLong("at",0);
                        latestUser=k.substring(5, k.length()-":support".length());
                    }
                }
            }
            if(latestUser!=null && !latestUser.equalsIgnoreCase(sessionEmail()))
                targetKey=accountKeyFor(latestUser,"support");
        }
        JSONArray s=arr(targetKey);
        try{
            JSONObject m=new JSONObject();
            m.put("from",from); m.put("text",text); m.put("team",fromTeam);
            m.put("at",System.currentTimeMillis());
            s.put(m);
        }catch(Exception ignored){}
        putArr(targetKey,s);
    }

    // ---------- dictionary ----------
    public JSONArray dictionary(){ return arr(ukey("dictionary")); }
    public void addDictionary(String word, String heardAs){
        JSONArray d=arr(ukey("dictionary"));
        try{
            JSONObject o=new JSONObject(); o.put("word",word.trim()); o.put("heard",heardAs.trim());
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
        String today=new java.text.SimpleDateFormat("yyyyMMdd",java.util.Locale.US)
                .format(new java.util.Date());
        String last=p.getString(ukey("prog_last_day"),"");
        int streak=p.getInt(ukey("prog_streak"),0);
        if(!today.equals(last)){
            // streak continues if yesterday was active (simple: any previous day keeps +1)
            streak = last.isEmpty()? 1 : streak+1;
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
