package com.socialwhisper.voiceoverflow;

import java.util.HashMap;
import java.util.Map;

/** 14-language UI strings. Order: en hi ur bn ta te mr gu pa es pt fr ar id */
public final class Lang {
    public static final String[] CODES = {"en","hi","ur","bn","ta","te","mr","gu","pa","es","pt","fr","ar","id"};
    public static final String[] NAMES = {"English","हिन्दी","اردو","বাংলা","தமிழ்","తెలుగు","मराठी","ગુજરાતી","ਪੰਜਾਬੀ","Español","Português","Français","العربية","Bahasa Indonesia"};
    public static volatile int current = 0; // English default; user can switch anytime
    private static final Map<String,String[]> S = new HashMap<>();
    private Lang(){}
    private static int safeCurrent(){
        int c = current;
        return (c >= 0 && c < CODES.length) ? c : 0;
    }
    public static boolean isRtl(){ String code = CODES[safeCurrent()]; return code.equals("ur")||code.equals("ar"); }
    public static boolean isMarathi(){ return safeCurrent() == 6; }
    public static String t(String key){
        String[] a=S.get(key); if(a==null) return key;
        int c=safeCurrent();
        if(c>=a.length) c=0;
        String v=a[c]; return (v==null||v.isEmpty())?a[0]:v;
    }
    private static void p(String k,String...v){ S.put(k,v); }
    static{
p("home","Home","घर","ہوم","হোম","முகப்பு","హోమ్","मुख्यपृष्ठ","હોમ","ਘਰ","Inicio","Início","Accueil","الرئيسية","Beranda");
p("previous","Previous","पिछला","پچھلا","আগের","முந்தைய","గతం","मागील","પાછલું","ਪਿਛਲਾ","Anterior","Anterior","Précédent","السابق","Sebelumnya");
p("dictionary","Dictionary","शब्दकोश","لغت","অভিধান","அகராதி","నిఘంటువు","शब्दकोश","શબ્દકોશ","ਸ਼ਬਦਕੋਸ਼","Diccionario","Dicionário","Dictionnaire","القاموس","Kamus");
p("snippets","Snippets","छोटे हिस्से","ٹکڑے","স্নিপেট","துணுக்குகள்","స్నిప్పెట్లు","तुकडे","સ્નિપેટ્સ","ਟੁਕੜੇ","Fragmentos","Trechos","Extraits","مقتطفات","Cuplikan");
p("support","Help Center","हेल्प सेंटर","ہیلپ سینٹر","হেল্প সেন্টার","உதவி மையம்","సహాయ కేంద్రం","मदत केंद्र","મદદ કેન્દ્ર","ਮਦਦ ਕੇਂਦਰ","Centro de ayuda","Central de ajuda","Centre d'aide","مركز المساعدة","Pusat Bantuan");
p("settings","Settings","सेटिंग","ترتیبات","সেটিংস","அமைப்புகள்","సెట్టింగులు","सेटिंग्ज","સેટિંગ્સ","ਸੈਟਿੰਗਾਂ","Ajustes","Configurações","Paramètres","الإعدادات","Pengaturan");
p("add_script","Add Script","स्क्रिप्ट डालो","اسکرپٹ شامل کریں","স্ক্রিপ্ট যোগ করুন","ஸ்கிரிப்ட் சேர்","స్క్రిప్ట్ జోడించు","स्क्रिप्ट टाका","સ્ક્રિપ્ટ ઉમેરો","ਸਕ੍ਰਿਪਟ ਪਾਓ","Añadir guion","Adicionar roteiro","Ajouter un script","إضافة نص","Tambah Naskah");
p("tools","Tools","टूल्स","اوزار","টুলস","கருவிகள்","సాధనాలు","टूल्स","ટૂલ્સ","ਟੂਲ","Herramientas","Ferramentas","Outils","الأدوات","Alat");
p("glitch","Glitch Test","ग्लिच टेस्ट","گلچ ٹیسٹ","গ্লিচ টেস্ট","கிளிட்ச் சோதனை","గ్లిచ్ టెస్ట్","ग्लिच टेस्ट","ગ્લિચ ટેસ્ટ","ਗਲਿਚ ਟੈਸਟ","Prueba","Teste","Test","اختبار","Tes Glitch");
p("back","Back","वापस","واپس","ফিরে যান","பின்","వెనక్కి","मागे","પાછા","ਵਾਪਸ","Atrás","Voltar","Retour","رجوع","Kembali");
p("lock","Lock Script","लॉक करो","لاک کریں","লক করুন","பூட்டு","లాక్ చేయి","लॉक करा","લૉક કરો","ਲਾਕ ਕਰੋ","Bloquear","Bloquear","Verrouiller","قفل","Kunci");
p("studio","Studio","रिकॉर्डिंग","اسٹوڈیو","স্টুডিও","ஸ்டுடியோ","స్టూడియో","स्टुडिओ","સ્ટુડિયો","ਸਟੂਡੀਓ","Estudio","Estúdio","Studio","الاستوديو","Studio");
p("line_suno","Listen to line","लाइन सुनो","لائن سنیں","লাইন শুনুন","வரியைக் கேள்","లైన్ విను","ओळ ऐका","લાઇન સાંભળો","ਲਾਈਨ ਸੁਣੋ","Escuchar línea","Ouvir linha","Écouter","استمع للسطر","Dengar baris");
p("speak_start","Tap to speak","बोलना शुरू करो","بولنا شروع کریں","বলা শুরু করুন","பேசத் தொடங்கு","మాట్లాడటం మొదలు","बोलायला सुरू करा","બોલવાનું શરૂ કરો","ਬੋਲਣਾ ਸ਼ੁਰੂ ਕਰੋ","Toca para hablar","Toque para falar","Appuyez pour parler","اضغط للتحدث","Ketuk untuk bicara");
p("hold_speak","Hold to speak","दबाकर रखो और बोलो","دبائے رکھیں اور بولیں","চেপে ধরে বলুন","அழுத்திப் பிடித்துப் பேசு","నొక్కి పట్టుకుని మాట్లాడు","दाबून धरा व बोला","દબાવી રાખીને બોલો","ਦਬਾ ਕੇ ਰੱਖੋ ਤੇ ਬੋਲੋ","Mantén y habla","Segure e fale","Maintenez et parlez","اضغط مطولاً وتحدث","Tahan untuk bicara");
p("speak_stop","Tap to stop","बोलना बंद करो","بولنا بند کریں","বলা বন্ধ করুন","பேசுவதை நிறுத்து","మాట్లాడటం ఆపు","बोलणे थांबवा","બોલવાનું બંધ કરો","ਬੋਲਣਾ ਬੰਦ ਕਰੋ","Toca para parar","Toque para parar","Appuyez pour arrêter","اضغط للإيقاف","Ketuk untuk berhenti");
p("cancel","Cancel","रद्द करो","منسوخ کریں","বাতিল","ரத்து","రద్దు","रद्द करा","રદ કરો","ਰੱਦ ਕਰੋ","Cancelar","Cancelar","Annuler","إلغاء","Batal");
p("download","Download","डाउनलोड करो","ڈاؤن لوڈ کریں","ডাউনলোড","பதிவிறக்கு","డౌన్‌లోడ్","डाउनलोड करा","ડાઉનલોડ કરો","ਡਾਊਨਲੋਡ ਕਰੋ","Descargar","Baixar","Télécharger","تنزيل","Unduh");
p("share","Share","शेयर करो","شیئر کریں","শেয়ার","பகிர்","షేర్","शेअर करा","શેર કરો","ਸ਼ੇਅਰ ਕਰੋ","Compartir","Compartilhar","Partager","مشاركة","Bagikan");
p("ready","Ready","तैयार है","تیار ہے","প্রস্তুত","தயார்","సిద్ధం","तयार आहे","તૈયાર છે","ਤਿਆਰ ਹੈ","Listo","Pronto","Prêt","جاهز","Siap");
p("sign_in","Sign in","साइन इन","سائن ان","সাইন ইন","உள்நுழை","సైన్ ఇన్","साइन इन","સાઇન ઇન","ਸਾਈਨ ਇਨ","Iniciar sesión","Entrar","Se connecter","تسجيل الدخول","Masuk");
p("sign_up","Sign up","अकाउंट बनाओ","اکاؤنٹ بنائیں","অ্যাকাউন্ট তৈরি","கணக்கு உருவாக்கு","ఖాతా సృష్టించు","खाते बनवा","એકાઉન્ટ બનાવો","ਅਕਾਊਂਟ ਬਣਾਓ","Crear cuenta","Criar conta","Créer un compte","إنشاء حساب","Buat akun");
p("continue_google","Continue with Google","Google से आगे बढ़ो","گوگل سے جاری رکھیں","Google দিয়ে চালিয়ে যান","Google உடன் தொடர்","Googleతో కొనసాగించు","Google ने पुढे जा","Google સાથે આગળ વધો","Google ਨਾਲ ਅੱਗੇ ਵਧੋ","Continuar con Google","Continuar com Google","Continuer avec Google","المتابعة مع Google","Lanjut dengan Google");
p("email","Email","ईमेल","ای میل","ইমেল","மின்னஞ்சல்","ఇమెయిల్","ईमेल","ઇમેઇલ","ਈਮੇਲ","Correo","E-mail","E-mail","البريد","Email");
p("password","Password","पासवर्ड","پاس ورڈ","পাসওয়ার্ড","கடவுச்சொல்","పాస్‌వర్డ్","पासवर्ड","પાસવર્ડ","ਪਾਸਵਰਡ","Contraseña","Senha","Mot de passe","كلمة المرور","Kata sandi");
p("name","Name","नाम","نام","নাম","பெயர்","పేరు","नाव","નામ","ਨਾਂ","Nombre","Nome","Nom","الاسم","Nama");
p("sign_out","Sign out","साइन आउट","سائن آؤٹ","সাইন আউট","வெளியேறு","సైన్ అవుట్","साइन आउट","સાઇન આઉટ","ਸਾਈਨ ਆઉਟ","Cerrar sesión","Sair","Se déconnecter","تسجيل الخروج","Keluar");
p("account","Account","अकाउंट","اکاؤنٹ","অ্যাকাউন্ট","கணக்கு","ఖాతా","खाते","એકાઉન્ટ","ਅਕਾਊਂਟ","Cuenta","Conta","Compte","الحساب","Akun");
p("about","About","ऐप के बारे में","ایپ کے بارے میں","সম্পর্কে","பற்றி","గురించి","बद्दल","વિશે","ਬਾਰੇ","Acerca de","Sobre","À propos","حول","Tentang");
p("language","Language","भाषा","زبان","ভাষা","மொழி","భాష","भाषा","ભાષા","ਭਾਸ਼ਾ","Idioma","Idioma","Langue","اللغة","Bahasa");
p("privacy","Privacy Policy","प्राइवेसी पॉलिसी","پرائیویسی پالیسی","গোপনীয়তা নীতি","தனியுரிமை","గోప్యతా విధానం","गोपनीयता धोरण","ગોપનીયતા નીતિ","ਪਰਾਈਵੇਸੀ ਨੀਤੀ","Privacidad","Privacidade","Confidentialité","الخصوصية","Privasi");
p("terms","Terms","शर्तें","شرائط","শর্তাবলী","விதிமுறைகள்","నిబంధనలు","अटी","શરતો","ਸ਼ਰਤਾਂ","Términos","Termos","Conditions","الشروط","Syarat");
p("mic_test","Mic test","माइक जाँच","مائیک ٹیسٹ","মাইক পরীক্ষা","மைக் சோதனை","మైక్ టెస్ట్","माइक तपासणी","માઇક ટેસ્ટ","ਮਾਈਕ ਟੈਸਟ","Prueba de micrófono","Teste de microfone","Test micro","اختبار الميكروفون","Tes mikrofon");
p("read_aloud","Read aloud","ऐप की आवाज़","آواز پڑھنا","জোরে পড়া","சத்தமாகப் படி","బిగ్గరగా చదువు","मोठ्याने वाचा","મોટેથી વાંચો","ਉੱਚੀ ਪੜ੍ਹੋ","Leer en voz alta","Ler em voz alta","Lecture vocale","القراءة بصوت","Baca keras");
p("delete","Delete","हटाओ","حذف کریں","মুছুন","நீக்கு","తొలగించు","हटवा","કાઢી નાખો","ਹਟਾਓ","Eliminar","Excluir","Supprimer","حذف","Hapus");
p("load","Open","खोलो","کھولیں","খুলুন","திற","తెరువు","उघडा","ખોલો","ਖੋਲ੍ਹੋ","Abrir","Abrir","Ouvrir","فتح","Buka");
p("hear","Listen","सुनो","سنیں","শুনুন","கேள்","విను","ऐका","સાંભળો","ਸੁਣੋ","Escuchar","Ouvir","Écouter","استمع","Dengar");
p("save","Save","सेव करो","محفوظ کریں","সেভ করুন","சேமி","సేవ్ చేయి","जतन करा","સેવ કરો","ਸੇਵ ਕਰੋ","Guardar","Salvar","Enregistrer","حفظ","Simpan");
p("search","Search","ढूँढो","تلاش کریں","খুঁজুন","தேடு","వెతుకు","शोधा","શોધો","ਲੱਭੋ","Buscar","Buscar","Rechercher","بحث","Cari");
p("practice","Practice Mode","प्रैक्टिस","مشق","অনুশীলন","பயிற்சி","సాధన","सराव","પ્રેક્ટિસ","ਅਭਿਆਸ","Práctica","Prática","Entraînement","تدريب","Latihan");
p("progress","My Progress","मेरी तरक्की","میری پیش رفت","আমার অগ্রগতি","என் முன்னேற்றம்","నా పురోగతి","माझी प्रगती","મારી પ્રગતિ","ਮੇਰੀ ਤਰੱਕੀ","Mi progreso","Meu progresso","Mon progrès","تقدمي","Kemajuanku");
p("projects","My Projects","मेरे प्रोजेक्ट","میرے منصوبے","আমার প্রকল্প","என் திட்டங்கள்","నా ప్రాజెక్టులు","माझे प्रकल्प","મારા પ્રોજેક્ટ","ਮੇਰੇ ਪ੍ਰੋਜੈਕਟ","Mis proyectos","Meus projetos","Mes projets","مشاريعي","Proyekku");
p("room_check","Room Check","कमरे की जाँच","کمرے کی جانچ","ঘর পরীক্ষা","அறை சோதனை","గది తనిఖీ","खोली तपासणी","રૂમ ચેક","ਕਮਰਾ ਜਾਂਚ","Revisar sala","Verificar sala","Vérifier la pièce","فحص الغرفة","Cek ruangan");
p("hard_words","Hard Words Trainer","मुश्किल शब्द","مشکل الفاظ","কঠিন শব্দ","கடின சொற்கள்","కష్ట పదాలు","अवघड शब्द","અઘરા શબ્દો","ਔਖੇ ਸ਼ਬਦ","Palabras difíciles","Palavras difíceis","Mots difficiles","الكلمات الصعبة","Kata sulit");
p("duration","Duration Planner","समय प्लानर","دورانیہ","সময় পরিকল্পনা","கால திட்டம்","వ్యవధి ప్లానర్","वेळ नियोजन","સમય પ્લાનર","ਸਮਾਂ ਪਲਾਨਰ","Duración","Duração","Durée","المدة","Durasi");
p("mistake_scan","Mistake Scan","गलती जाँच","غلطی جانچ","ভুল পরীক্ষা","தவறு சோதனை","పొరపాటు తనిఖీ","चूक तपासणी","ભૂલ તપાસ","ਗਲਤੀ ਜਾਂਚ","Revisar errores","Verificar erros","Vérifier erreurs","فحص الأخطاء","Cek kesalahan");
p("voice_notes","Voice Notes","वॉइस नोट","وائس نوٹ","ভয়েস নোট","குரல் குறிப்புகள்","వాయిస్ నోట్స్","व्हॉइस नोट्स","વૉઇસ નોટ્સ","ਵੌਇਸ ਨੋਟ","Notas de voz","Notas de voz","Notes vocales","ملاحظات صوتية","Catatan suara");
p("export","Export Pack","एक्सपोर्ट पैक","ایکسپورٹ","রপ্তানি প্যাক","ஏற்றுமதி","ఎగుమతి ప్యాక్","एक्सपोर्ट पॅक","એક્સપોર્ટ પેક","ਐਕਸਪੋਰਟ ਪੈਕ","Exportar","Exportar","Exporter","تصدير","Ekspor");
p("report","Report","रिपोर्ट","رپورٹ","রিপোর্ট","அறிக்கை","నివేదిక","अहवाल","રિપોર્ટ","ਰਿਪੋਰਟ","Informe","Relatório","Rapport","تقرير","Laporan");
p("feedback","Feedback","फीडबैक","رائے","মতামত","கருத்து","అభిప్రాయం","अभिप्राय","પ્રતિસાદ","ਫੀਡਬੈਕ","Comentarios","Feedback","Avis","ملاحظات","Masukan");
p("how","How it works","कैसे काम करता है","کیسے کام کرتا ہے","কীভাবে কাজ করে","எப்படி வேலை செய்கிறது","ఎలా పనిచేస్తుంది","कसे काम करते","કેવી રીતે કામ કરે છે","ਕਿਵੇਂ ਕੰਮ ਕਰਦਾ ਹੈ","Cómo funciona","Como funciona","Comment ça marche","كيف يعمل","Cara kerja");
p("voice_guide","Voice guide","आवाज़ गाइड","آواز گائیڈ","ভয়েস গাইড","குரல் வழிகாட்டி","వాయిస్ గైడ్","आवाज मार्गदर्शक","અવાજ માર્ગદર્શિકા","ਆਵਾਜ਼ ਗਾਈਡ","Guía de voz","Guia de voz","Guide vocal","دليل الصوت","Panduan suara");
p("owner_control","Owner Control","ओनर कंट्रोल","مالک کنٹرول","মালিক নিয়ন্ত্রণ","உரிமையாளர் கட்டுப்பாடு","యజమాని నియంత్రణ","मालक नियंत्रण","માલિક નિયંત્રણ","ਮਾਲਕ ਕੰਟਰੋਲ","Control del dueño","Controle do dono","Contrôle propriétaire","تحكم المالك","Kontrol Pemilik");
p("premium","Premium","प्रीमियम","پریمیم","প্রিমিয়াম","பிரீமியம்","ప్రీమియం","प्रीमियम","પ્રીમિયમ","ਪ੍ਰੀਮੀਅਮ","Premium","Premium","Premium","بريميوم","Premium");
p("welcome","Welcome","स्वागत है","خوش آمدید","স্বাগতম","வரவேற்கிறோம்","స్వాగతం","स्वागत आहे","સ્વાગત છે","ਸਵਾਗਤ ਹੈ","Bienvenido","Bem-vindo","Bienvenue","مرحباً","Selamat datang");
p("paste_hint","Paste your script here","यहाँ स्क्रिप्ट पेस्ट करो","یہاں اسکرپٹ چسپاں کریں","এখানে স্ক্রিপ্ট পেস্ট করুন","இங்கே ஸ்கிரிப்டை ஒட்டு","ఇక్కడ స్క్రిప్ట్ అతికించు","इथे स्क्रिप्ट पेस्ट करा","અહીં સ્ક્રિપ્ટ પેસ્ટ કરો","ਇੱਥੇ ਸਕ੍ਰਿਪਟ ਪੇਸਟ ਕਰੋ","Pega tu guion aquí","Cole seu roteiro aqui","Collez votre script ici","الصق النص هنا","Tempel naskah di sini");
p("words","words","शब्द","الفاظ","শব্দ","சொற்கள்","పదాలు","शब्द","શબ્દો","ਸ਼ਬਦ","palabras","palavras","mots","كلمات","kata");
p("lines","lines","लाइनें","لائنیں","লাইন","வரிகள்","లైన్లు","ओळी","લાઇનો","ਲਾਈਨਾਂ","líneas","linhas","lignes","أسطر","baris");
p("retake","Retake","फिर बोलो","دوبارہ بولیں","আবার বলুন","மீண்டும் பேசு","మళ్లీ చెప్పు","पुन्हा बोला","ફરી બોલો","ਫਿਰ ਬੋਲੋ","Repetir","Refazer","Refaire","إعادة","Ulangi");
p("keep","Keep & move on","ठीक है, आगे बढ़ो","ٹھیک ہے، آگے بڑھیں","ঠিক আছে, এগিয়ে যান","சரி, தொடர்","సరే, ముందుకు","ठीक आहे, पुढे जा","બરાબર, આગળ વધો","ਠੀਕ ਹੈ, ਅੱਗੇ ਵਧੋ","Guardar y seguir","Manter e seguir","Garder et continuer","حفظ ومتابعة","Simpan & lanjut");
p("choose_lines","Choose my own lines","अपनी लाइनें खुद चुनो","اپنی لائنیں خود چنیں","নিজের লাইন বেছে নিন","என் வரிகளைத் தேர்","నా లైన్లు ఎంచుకో","माझ्या ओळी निवडा","મારી લાઇનો પસંદ કરો","ਮੇਰੀਆਂ ਲਾਈਨਾਂ ਚੁਣੋ","Elegir mis líneas","Escolher minhas linhas","Choisir mes lignes","اختر أسطري","Pilih barisku");
p("edit_lines","Edit lines","लाइनें बदलो","لائنیں بدلیں","লাইন বদলান","வரிகளை மாற்று","లైన్లు మార్చు","ओळी बदला","લાઇનો બદલો","ਲਾਈਨਾਂ ਬਦਲੋ","Editar líneas","Editar linhas","Modifier les lignes","تعديل الأسطر","Ubah baris");
p("my_lines","My lines","मेरी लाइनें","میری لائنیں","আমার লাইন","என் வரிகள்","నా లైన్లు","माझ्या ओळी","મારી લાઇનો","ਮੇਰੀਆਂ ਲਾਈਨਾਂ","Mis líneas","Minhas linhas","Mes lignes","أسطري","Barisku");
p("director","Director Report","डायरेक्टर रिपोर्ट","ڈائریکٹر رپورٹ","পরিচালক রিপোর্ট","இயக்குனர் அறிக்கை","డైరెక్టర్ నివేదిక","दिग्दर्शक अहवाल","ડિરેક્ટર રિપોર્ટ","ਡਾਇਰੈਕਟਰ ਰਿਪੋਰਟ","Informe del director","Relatório do diretor","Rapport du réalisateur","تقرير المخرج","Laporan Sutradara");
p("send","Send","भेजो","بھیجیں","পাঠান","அனுப்பு","పంపు","पाठवा","મોકલો","ਭੇਜੋ","Enviar","Enviar","Envoyer","إرسال","Kirim");
p("type_message","Type your message","अपना मैसेज लिखो","اپنا پیغام لکھیں","আপনার বার্তা লিখুন","உங்கள் செய்தியை எழுது","మీ సందేశం రాయండి","तुमचा संदेश लिहा","તમારો સંદેશ લખો","ਆਪਣਾ ਸੁਨੇਹਾ ਲਿਖੋ","Escribe tu mensaje","Escreva sua mensagem","Écrivez votre message","اكتب رسالتك","Tulis pesanmu");
p("clear","Clear","साफ़ करो","صاف کریں","পরিষ্কার করুন","அழி","శుభ్రం చేయి","साफ करा","સાફ કરો","ਸਾਫ਼ ਕਰੋ","Limpiar","Limpar","Effacer","مسح","Bersihkan");
p("play","Play","सुनो","چلائیں","চালান","இயக்கு","ప్లే చేయి","वाजवा","વગાડો","ਚਲਾਓ","Reproducir","Reproduzir","Lire","تشغيل","Putar");
p("pause","Pause","रोको","روکیں","থামান","இடைநிறுத்து","ఆపు","थांबवा","અટકાવો","ਰੋਕੋ","Pausar","Pausar","Pause","إيقاف مؤقت","Jeda");
p("gemini","Gemini","जेमिनी","جیمنی","জেমিনি","ஜெமினி","జెమినీ","जेमिनी","જેમિની","ਜੈਮਿਨੀ","Gemini","Gemini","Gemini","Gemini","Gemini");
p("gemini_setup","Gemini Setup","जेमिनी सेटअप","جیمنی سیٹ اپ","জেমিনি সেটআপ","ஜெமினி அமைப்பு","జెమినీ సెటప్","जेमिनी सेटअप","જેમિની સેટઅપ","ਜੈਮਿਨੀ ਸੈਟਅੱਪ","Configurar Gemini","Configurar Gemini","Configurer Gemini","إعداد Gemini","Pengaturan Gemini");
p("smart_rescue","Smart Rescue Backup Ear","स्मार्ट रेस्क्यू बैकअप कान","اسمارٹ ریسکیو","স্মার্ট রেসকিউ","ஸ்மார்ட் ரெஸ்க்யூ","స్మార్ట్ రెస్క్యూ","स्मार्ट रेस्क्यू","સ્માર્ટ રેસ્ક્યૂ","ਸਮਾਰਟ ਰੈਸਕਿਊ","Rescate inteligente","Resgate inteligente","Secours intelligent","الإنقاذ الذكي","Penyelamatan Cerdas");
p("slow_listen","Listen Slowly","धीरे सुनो","آہستہ سنیں","ধীরে শুনুন","மெதுவாகக் கேள்","నెమ్మదిగా విను","हळू ऐका","ધીમે સાંભળો","ਹੌਲੀ ਸੁਣੋ","Escuchar lento","Ouvir devagar","Écouter lentement","استمع ببطء","Dengar perlahan");
p("where_am_i","Where Am I","मैं कहाँ हूँ","میں کہاں ہوں","আমি কোথায়","நான் எங்கே","నేను ఎక్కడ","मी कुठे आहे","હું ક્યાં છું","ਮੈਂ ਕਿੱਥੇ ਹਾਂ","Dónde estoy","Onde estou","Où suis-je","أين أنا","Saya di mana");
p("auto_stop","Auto-stop on Silence","चुप्पी पर खुद बंद","خاموشی پر خود بند","নীরবতায় নিজে বন্ধ","மௌனத்தில் தானாக நிறுத்து","నిశ్శబ్దంలో ఆటో ఆపు","शांततेवर आपोआप बंद","શાંતિ પર જાતે બંધ","ਚੁੱਪ ਤੇ ਆਪੇ ਬੰਦ","Parar en silencio","Parar no silêncio","Arrêt au silence","إيقاف عند الصمت","Berhenti saat senyap");
p("quiet_mode","Quiet Mode","धीमी आवाज़ मोड","ہلکی آواز موڈ","আস্তে মোড","மெல்லிய குரல் முறை","మెల్లని మోడ్","हळू आवाज मोड","ધીમો અવાજ મોડ","ਹੌਲੀ ਆਵਾਜ਼ ਮੋਡ","Modo suave","Modo suave","Mode doux","الوضع الهادئ","Mode pelan");
p("countdown","3-2-1 Countdown","तीन दो एक गिनती","گنتی","গণনা","எண்ணிக்கை","లెక్కింపు","मोजणी","ગણતરી","ਗਿਣਤੀ","Cuenta atrás","Contagem","Compte à rebours","العد التنازلي","Hitung mundur");
p("waveform","Waveform","आवाज़ की लहर","لہر","তরঙ্গ","அலைவடிவம்","తరంగం","लहर","તરંગ","ਲਹਿਰ","Onda","Onda","Onde","الموجة","Gelombang");
p("checklist","Perfect Checklist","परफेक्ट चेकलिस्ट","چیک لسٹ","চেকলিস্ট","சரிபார்ப்பு","చెక్‌లిస్ట్","चेकलिस्ट","ચેકલિસ્ટ","ਚੈੱਕਲਿਸਟ","Lista perfecta","Lista perfeita","Liste parfaite","قائمة التحقق","Daftar periksa");
p("undo","Undo","वापस लाओ","واپس لائیں","ফিরিয়ে আনুন","மீட்டமை","రద్దు చేయి","मागे घ्या","પાછું લાવો","ਵਾਪਸ ਲਿਆਓ","Deshacer","Desfazer","Annuler","تراجع","Urungkan");
p("locked_take","Take Locked","रिकॉर्डिंग लॉक","لاک","লক করা","பூட்டப்பட்டது","లాక్","लॉक केले","લૉક","ਲਾਕ","Bloqueado","Bloqueado","Verrouillé","مقفل","Terkunci");
p("weak_take","Weak Take","कमज़ोर रिकॉर्डिंग","کمزور ریکارڈنگ","দুর্বল রেকর্ডিং","பலவீனமான பதிவு","బలహీన రికార్డింగ్","कमकुवत रेकॉर्डिंग","નબળું રેકોર્ડિંગ","ਕਮਜ਼ੋਰ ਰਿਕਾਰਡਿੰਗ","Grabación débil","Gravação fraca","Prise faible","تسجيل ضعيف","Rekaman lemah");
p("fast_flow","Fast Flow","तेज़ फ्लो","تیز فلو","দ্রুত ফ্লো","வேக ஓட்டம்","వేగ ఫ్లో","जलद फ्लो","ઝડપી ફ્લો","ਤੇਜ਼ ਫਲੋ","Flujo rápido","Fluxo rápido","Flux rapide","تدفق سريع","Alur cepat");
p("blooper_fix","Blooper Fix","गलती ठीक करो","غلطی ٹھیک کریں","ভুল ঠিক করুন","தவறைச் சரி செய்","పొరపాటు సరిచేయి","चूक दुरुस्त करा","ભૂલ સુધારો","ਗਲਤੀ ਠੀਕ ਕਰੋ","Corregir error","Corrigir erro","Corriger","إصلاح الخطأ","Perbaiki kesalahan");
p("heatmap","Mistake Heatmap","गलती का नक्शा","غلطی کا نقشہ","ভুলের মানচিত্র","தவறு வரைபடம்","పొరపాటు మ్యాప్","चुकांचा नकाशा","ભૂલ નકશો","ਗਲਤੀ ਨਕਸ਼ਾ","Mapa de errores","Mapa de erros","Carte des erreurs","خريطة الأخطاء","Peta kesalahan");
p("best_take","Best Take","सबसे अच्छी रिकॉर्डिंग","بہترین ریکارڈنگ","সেরা রেকর্ডিং","சிறந்த பதிவு","ఉత్తమ రికార్డింగ్","सर्वोत्तम रेकॉर्डिंग","શ્રેષ્ઠ રેકોર્ડિંગ","ਸਭ ਤੋਂ ਵਧੀਆ ਰਿਕਾਰਡਿੰਗ","Mejor grabación","Melhor gravação","Meilleure prise","أفضل تسجيل","Rekaman terbaik");
p("flow_coach","Flow Coach","फ्लो कोच","فلو کوچ","ফ্লো কোচ","ஓட்ட பயிற்சியாளர்","ఫ్లో కోచ్","फ्लो कोच","ફ્લો કોચ","ਫਲੋ ਕੋਚ","Entrenador de flujo","Treinador de fluxo","Coach de flux","مدرب التدفق","Pelatih alur");
p("version","Version","वर्ज़न","ورژن","সংস্করণ","பதிப்பு","వెర్షన్","आवृत्ती","વર્ઝન","ਵਰਜ਼ਨ","Versión","Versão","Version","الإصدار","Versi");
p("on","ON","चालू","آن","চালু","இயக்கு","ఆన్","चालू","ચાલુ","ਚਾਲੂ","ON","ON","ON","تشغيل","ON");
p("off","OFF","बंद","بند","বন্ধ","அணை","ఆఫ్","बंद","બંધ","ਬੰਦ","OFF","OFF","OFF","إيقاف","OFF");
p("exit","Exit","बाहर","باہر","বেরিয়ে যান","வெளியேறு","బయటకు","बाहेर","બહાર","ਬਾਹਰ","Salir","Sair","Quitter","خروج","Keluar");
p("line_word","Line","लाइन","لائن","লাইন","வரி","లైన్","ओळ","લાઇન","ਲਾਈਨ","Línea","Linha","Ligne","سطر","Baris");
p("tagline","Record scripts line by line with fast offline checking.","स्क्रिप्ट लाइन बाय लाइन रिकॉर्ड करें, तेज़ ऑफ़लाइन जाँच के साथ।","تیز آف لائن جانچ کے ساتھ اسکرپٹ لائن بہ لائن ریکارڈ کریں۔","দ্রুত অফলাইন যাচাইসহ লাইন ধরে স্ক্রিপ্ট রেকর্ড করুন।","வேகமான ஆஃப்லைன் சரிபார்ப்புடன் வரிவரியாக பதிவு செய்யுங்கள்.","వేగవంతమైన ఆఫ్‌లైన్ చెక్‌తో లైన్ బై లైన్ రికార్డ్ చేయండి.","वेगवान ऑफलाइन तपासणीसह ओळींनुसार रेकॉर्ड करा.","ઝડપી ઑફલાઇન તપાસ સાથે લાઇન બાય લાઇન રેકોર્ડ કરો.","ਤੇਜ਼ ਆਫ਼ਲਾਈਨ ਜਾਂਚ ਨਾਲ ਲਾਈਨ ਦਰ ਲਾਈਨ ਰਿਕਾਰਡ ਕਰੋ।","Graba guiones línea por línea con revisión sin conexión.","Grave roteiros linha por linha com verificação offline.","Enregistrez ligne par ligne avec vérification hors ligne.","سجّل النصوص سطراً بسطر مع فحص سريع دون إنترنت.","Rekam naskah baris demi baris dengan cek offline cepat.");
p("desc_add_script","Paste a script and record line by line","स्क्रिप्ट पेस्ट करें और लाइन बाय लाइन बोलें","اسکرپٹ پیسٹ کریں اور لائن بہ لائن ریکارڈ کریں","স্ক্রিপ্ট পেস্ট করে লাইন ধরে রেকর্ড করুন","ஸ்கிரிப்டை ஒட்டி வரிவரியாக பதிவு செய்யவும்","స్క్రిప్ట్ పేస్ట్ చేసి లైన్ బై లైన్ రికార్డ్ చేయండి","स्क्रिप्ट पेस्ट करून ओळींनुसार रेकॉर्ड करा","સ્ક્રિપ્ટ પેસ્ટ કરીને લાઇન બાય લાઇન રેકોર્ડ કરો","ਸਕ੍ਰਿਪਟ ਪੇਸਟ ਕਰਕੇ ਲਾਈਨ ਦਰ ਲਾਈਨ ਰਿਕਾਰਡ ਕਰੋ","Pega un guion y graba línea por línea","Cole um roteiro e grave linha por linha","Collez un script et enregistrez ligne par ligne","الصق النص وسجّله سطراً بسطر","Tempel naskah dan rekam baris demi baris");
p("ai_assistant","AI Assistant","एआई असिस्टेंट","اے آئی اسسٹنٹ","এআই অ্যাসিস্ট্যান্ট","AI உதவியாளர்","AI సహాయకుడు","AI मदतनीस","AI સહાયક","AI ਸਹਾਇਕ","Asistente IA","Assistente IA","Assistant IA","مساعد الذكاء","Asisten AI");
p("desc_ai","Get hooks, titles, and script ideas","दमदार हुक, टाइटल और स्क्रिप्ट सुझाव पाएँ","ہکس، ٹائٹل اور اسکرپٹ آئیڈیاز حاصل کریں","হুক, টাইটেল ও স্ক্রিপ্ট আইডিয়া পান","ஹூக், தலைப்பு மற்றும் ஸ்கிரிப்ட் யோசனைகள்","హుక్స్, టైటిల్స్ మరియు స్క్రిప్ట్ ఐడియాలు","हुक, टायटल आणि स्क्रिप्ट कल्पना","હૂક, ટાઇટલ અને સ્ક્રિપ્ટ વિચારો","ਹੁੱਕ, ਟਾਈਟਲ ਅਤੇ ਸਕ੍ਰਿਪਟ ਸੁਝਾਅ","Crea ganchos, títulos e ideas de guion","Crie ganchos, títulos e ideias de roteiro","Créez accroches, titres et idées","احصل على أفكار وعناوين للنص","Dapatkan ide judul dan naskah");
p("desc_tools","Practice, room check, projects & progress","प्रैक्टिस, रूम चेक, प्रोजेक्ट और तरक्की","مشق، کمرے کی جانچ، پروجیکٹ اور پیش رفت","অনুশীলন, ঘর পরীক্ষা, প্রজেক্ট ও অগ্রগতি","பயிற்சி, அறை சோதனை, திட்டங்கள்","సాధన, గది తనిఖీ, ప్రాజెక్టులు","सराव, खोली तपासणी, प्रकल्प","પ્રેક્ટિસ, રૂમ ચેક, પ્રોજેક્ટ","ਅਭਿਆਸ, ਕਮਰਾ ਜਾਂਚ, ਪ੍ਰੋਜੈਕਟ","Práctica, sala, proyectos y progreso","Prática, sala, projetos e progresso","Entraînement, pièce, projets et progrès","تدريب وفحص الغرفة والمشاريع","Latihan, cek ruang, proyek");
p("desc_settings","Mic, voice reading, language & help","माइक, बोलकर पढ़ना, भाषा और मदद","مائیک، آواز پڑھنا، زبان اور مدد","মাইক, ভয়েস পড়া, ভাষা ও সহায়তা","மைக், குரல் வாசிப்பு, மொழி","మైక్, వాయిస్ రీడింగ్, భాష","माइक, वाचन, भाषा व मदत","માઇક, વાંચન, ભાષા અને મદદ","ਮਾਈਕ, ਪੜ੍ਹਨਾ, ਭਾਸ਼ਾ ਤੇ ਮਦਦ","Micrófono, lectura de voz e idioma","Microfone, leitura por voz e idioma","Micro, lecture vocale et langue","الميكروفون والقراءة واللغة","Mikrofon, baca suara & bahasa");
p("desc_how","Quick step-by-step recording guide","रिकॉर्डिंग का आसान स्टेप-बाय-स्टेप तरीका","ریکارڈنگ کا آسان طریقہ","রেকর্ডিংয়ের সহজ ধাপ","எளிய பதிவு வழிகாட்டி","సులభమైన రికార్డింగ్ గైడ్","सोपे रेकॉर्डिंग मार्गदर्शन","સરળ રેકોર્ડિંગ માર્ગદર્શિકા","ਸੌਖਾ ਰਿਕਾਰਡਿੰਗ ਗਾਈਡ","Guía rápida de grabación","Guia rápido de gravação","Guide rapide d'enregistrement","دليل سريع للتسجيل","Panduan rekam cepat");
p("desc_about","App version, publisher, privacy & terms","ऐप वर्ज़न, प्रकाशक, प्राइवेसी और शर्तें","ایپ ورژن، پبلشر، پرائیویسی اور شرائط","সংস্করণ, প্রকাশক, গোপনীয়তা ও শর্তাবলী","பதிப்பு, வெளியீட்டாளர், தனியுரிமை","వెర్షన్, ప్రచురణకర్త, గోప్యత","आवृत्ती, प्रकाशक, गोपनीयता व अटी","વર્ઝન, પ્રકાશક, ગોપનીયતા અને શરતો","ਵਰਜ਼ਨ, ਪ੍ਰਕਾਸ਼ਕ, ਪਰਾਈਵੇਸੀ ਤੇ ਸ਼ਰਤਾਂ","Versión, editor, privacidad y términos","Versão, editor, privacidade e termos","Version, éditeur, confidentialité","الإصدار والناشر والخصوصية","Versi, penerbit, privasi");
p("desc_practice","Test speaking a line without saving it","बिना सेव किए किसी लाइन की प्रैक्टिस करें","محفوظ کیے بغیر مشق کریں","সেভ না করে লাইন অনুশীলন করুন","சேமிக்காமல் வரியைப் பழகுங்கள்","సేవ్ చేయకుండా సాధన చేయండి","जतन न करता सराव करा","સેવ કર્યા વિના પ્રેક્ટિસ કરો","ਸੇਵ ਕੀਤੇ ਬਿਨਾਂ ਅਭਿਆਸ ਕਰੋ","Practica una línea sin guardarla","Pratique uma linha sem salvar","Entraînez-vous sans enregistrer","تدرّب دون حفظ","Latihan tanpa menyimpan");
p("desc_room_check","Measure room background noise level","कमरे के पीछे का शोर नापें","کمرے کا شور ناپیں","ঘরের শব্দের মাত্রা মাপুন","அறை இரைச்சலை அளவிடவும்","గది శబ్దాన్ని కొలవండి","खोलीतील आवाज मोजा","રૂમનો અવાજ માપો","ਕਮਰੇ ਦਾ ਸ਼ੋਰ ਮਾਪੋ","Mide el ruido de fondo de tu sala","Meça o ruído de fundo da sala","Mesurez le bruit ambiant","قس ضوضاء الغرفة","Ukur kebisingan ruangan");
p("desc_hard_words","Hear and practice tricky words slowly","मुश्किल शब्द धीरे सुनकर प्रैक्टिस करें","مشکل الفاظ آہستہ سنیں","কঠিন শব্দ ধীরে শুনে অভ্যাস করুন","கடின சொற்களை மெதுவாகக் கேளுங்கள்","కష్ట పదాలను నెమ్మదిగా వినండి","अवघड शब्द हळू ऐकून सराव करा","અઘરા શબ્દો ધીમે સાંભળો","ਔਖੇ ਸ਼ਬਦ ਹੌਲੀ ਸੁਣੋ","Escucha y practica palabras difíciles","Ouça e pratique palavras difíceis","Écoutez les mots difficiles","استمع للكلمات الصعبة ببطء","Dengar kata sulit perlahan");
p("desc_duration","Estimate word count for video length","वीडियो के सेकंड के हिसाब से शब्द जानें","ویڈیو کے وقت کے مطابق الفاظ جانیں","ভিডিওর সময়ের জন্য শব্দ সংখ্যা জানুন","வீடியோ நேரத்திற்கு ஏற்ப சொற்கள்","వీడియో సమయానికి తగిన పదాలు","व्हिडिओ वेळेनुसार शब्द मोजा","વિડિયો સમય મુજબ શબ્દો જાણો","ਵੀਡੀਓ ਸਮੇਂ ਲਈ ਸ਼ਬਦ ਜਾਣੋ","Calcula palabras según duración","Estime palavras pela duração","Estimez les mots selon la durée","احسب الكلمات حسب المدة","Hitung kata sesuai durasi");
p("desc_projects","Save, reopen, or copy your scripts","स्क्रिप्ट सेव करें, खोलें या कॉपी करें","اسکرپٹ محفوظ کریں یا کھولیں","স্ক্রিপ্ট সেভ, খুলুন বা কপি করুন","ஸ்கிரிப்டுகளைச் சேமித்து திறக்கவும்","స్క్రిప్ట్‌లను సేవ్ చేసి తెరవండి","स्क्रिप्ट जतन करा किंवा उघडा","સ્ક્રિપ્ટ સેવ કરો અથવા ખોલો","ਸਕ੍ਰਿਪਟ ਸੇਵ ਕਰੋ ਜਾਂ ਖੋਲ੍ਹੋ","Guarda, abre o copia tus guiones","Salve, abra ou copie roteiros","Enregistrez ou rouvrez vos scripts","احفظ نصوصك أو افتحها","Simpan atau buka naskah");
p("desc_progress","View completed lines and first-try rate","पूरी लाइनें और पहली बार पास होने का प्रतिशत","مکمل لائنیں اور پہلی کامیابی دیکھیں","সম্পন্ন লাইন ও প্রথম চেষ্টার হার","முடிந்த வரிகள் மற்றும் முதல் வெற்றி","పూర్తయిన లైన్లు, మొదటి విజయం","पूर्ण ओळी व पहिल्या प्रयत्नात यश","પૂર્ણ લાઇનો અને પ્રથમ સફળતા","ਪੂਰੀਆਂ ਲਾਈਨਾਂ ਤੇ ਪਹਿਲੀ ਸਫ਼ਲਤਾ","Ve tus líneas y tasa al primer intento","Veja linhas concluídas e acertos","Suivez vos lignes réussies","تابع أسطرك المكتملة","Lihat baris selesai dan progres");
p("desc_mic_settings","Hold/Tap mode, silence stop, quiet mode","होल्ड/टैप मोड, ऑटो स्टॉप और धीमी आवाज़","ہولڈ/ٹیپ موڈ، خود بند، ہلکی آواز","হোল্ড/ট্যাপ মোড ও অটো স্টপ","ஹோல்ட்/டேப் மற்றும் மௌன நிறுத்தம்","హోల్డ్/ట్యాప్ మోడ్, ఆటో ఆపు","होल्ड/टॅप मोड व ऑटो बंद","હોલ્ડ/ટેપ મોડ અને ઓટો બંધ","ਹੋਲਡ/ਟੈਪ ਮੋਡ ਤੇ ਆਪੇ ਬੰਦ","Modo mantener/tocar y parada automática","Modo segurar/tocar e parada automática","Mode maintien/clic et arrêt silence","وضع التثبيت/النقر والإيقاف التلقائي","Mode tahan/ketuk & berhenti otomatis");
p("desc_voice_settings","Language, TalkBack reading, tap sounds","भाषा, बोलकर पढ़ना, टैप आवाज़ और साइज़","زبان، آواز پڑھنا، کلک آواز اور سائز","ভাষা, ভয়েস পড়া, ট্যাপ সাউন্ড ও সাইজ","மொழி, குரல் வாசிப்பு, ஒலி மற்றும் அளவு","భాష, వాయిస్ రీడింగ్, ట్యాప్ శబ్దం","भाषा, वाचन, टॅप आवाज व आकार","ભાષા, વાંચન, ટેપ અવાજ અને કદ","ਭਾਸ਼ਾ, ਪੜ੍ਹਨਾ, ਟੈਪ ਆਵਾਜ਼ ਤੇ ਸਾਈਜ਼","Idioma, lectura por voz y sonidos","Idioma, leitura por voz e sons","Langue, lecture vocale et sons","اللغة والقراءة الصوتية والأصوات","Bahasa, baca suara & bunyi ketuk");
p("desc_help_settings","Replay walkthrough, guide & app info","ट्यूटोरियल फिर देखें, गाइड और ऐप जानकारी","ٹیوٹوریل، گائیڈ اور ایپ کی معلومات","টিউটোরিয়াল, গাইড ও অ্যাপ তথ্য","வழிகாட்டி மற்றும் ஆப் தகவல்","ట్యుటోరియల్, గైడ్ మరియు యాప్ వివరాలు","मार्गदर्शक, ट्यूटोरियल व माहिती","ટ્યુટોરિયલ, ગાઇડ અને માહિતી","ਟਿਊਟੋਰਿਅਲ, ਗਾਈਡ ਤੇ ਜਾਣਕਾਰੀ","Ver tutorial, guía e información","Ver tutorial, guia e informações","Tutoriel, guide et infos","إعادة الشرح والدليل والمعلومات","Ulangi tutorial & info aplikasi");
p("desc_account","Profile, plan status & sign out","प्रोफ़ाइल, प्लान और साइन आउट","پروفائل، پلان اور سائن آؤٹ","প্রোফাইল, প্ল্যান ও সাইন আউট","சுயவிவரம், திட்டம் மற்றும் வெளியேறு","ప్రొఫైల్, ప్లాన్ మరియు సైన్ అవుట్","प्रोफाईल, प्लॅन आणि साइन आउट","પ્રોફાઇલ, પ્લાન અને સાઇન આઉટ","ਪ੍ਰੋਫ਼ਾਈਲ, ਪਲਾਨ ਤੇ ਸਾਈਨ ਆਊਟ","Perfil, plan y cerrar sesión","Perfil, plano e sair","Profil, forfait et déconnexion","الملف الشخصي والخطة والخروج","Profil, paket & keluar");
p("desc_language","Change app display and voice language","ऐप और बोलने की भाषा बदलें","ایپ اور آواز کی زبان بدلیں","অ্যাপ ও ভয়েসের ভাষা পরিবর্তন করুন","ஆப் மற்றும் குரல் மொழியை மாற்றவும்","యాప్ మరియు వాయిస్ భాషను మార్చండి","अॅप आणि आवाजाची भाषा बदला","એપ અને અવાજની ભાષા બદલો","ਐਪ ਤੇ ਆਵਾਜ਼ ਦੀ ਭਾਸ਼ਾ ਬਦલો","Cambia el idioma de la app y voz","Altere o idioma do app e da voz","Changez la langue de l'app et voix","غيّر لغة التطبيق والصوت","Ubah bahasa aplikasi dan suara");
p("desc_privacy","How your recordings and data stay safe","तुम्हारी आवाज़ और डेटा कैसे सुरक्षित रहते हैं","آپ کی آواز اور ڈیٹا کیسے محفوظ ہے","আপনার অডিও ও ডেটা কীভাবে নিরাপদ","உங்கள் குரல் மற்றும் தரவு பாதுகாப்பு","మీ ఆడియో మరియు డేటా భద్రత","तुमचा आवाज व डेटा कसा सुरक्षित आहे","તમારો અવાજ અને ડેટા સુરક્ષા","ਤੁਹਾਡੀ ਆਵਾਜ਼ ਤੇ ਡੇਟਾ ਸੁਰੱਖਿਆ","Cómo se protegen tu voz y datos","Como sua voz e dados ficam seguros","Comment vos données restent sûres","كيف تبقى تسجيلاتك آمنة","Cara rekaman dan data tetap aman");
p("desc_terms","Usage rules and service terms","ऐप इस्तेमाल करने के नियम और शर्तें","استعمال کے اصول اور شرائط","ব্যবহারের নিয়ম ও শর্তাবলী","பயன்பாட்டு விதிமுறைகள்","వినియోగ నియమాలు మరియు షరతులు","वापराचे नियम आणि अटी","ઉપયોગના નિયમો અને શરતો","ਵਰਤੋਂ ਦੇ ਨਿਯਮ ਤੇ ਸ਼ਰਤਾਂ","Reglas de uso y términos","Regras de uso e termos","Règles d'utilisation et conditions","قواعد الاستخدام والشروط","Aturan pakai dan ketentuan");
p("desc_support_about","Ask questions or report any issue","सवाल पूछें या कोई दिक्कत बताएं","سوال پوچھیں یا مسئلہ بتائیں","প্রশ্ন করুন বা সমস্যা জানান","கேள்வி கேளுங்கள் அல்லது புகார்","ప్రశ్న అడగండి లేదా సమస్య చెప్పండి","प्रश्न विचारा किंवा तक्रार करा","પ્રશ્ન પૂછો અથવા સમસ્યા જણાવો","ਸਵਾਲ ਪੁੱਛੋ ਜਾਂ ਦਿੱਕਤ ਦੱਸੋ","Haz preguntas o reporta problemas","Tire dúvidas ou reporte erros","Posez vos questions ou signalez","اسأل أو أبلغ عن مشكلة","Tanya atau laporkan masalah");
p("desc_sign_out","Sign out from this device","इस फोन से साइन आउट करें","اس فون سے سائن آؤٹ کریں","এই ডিভাইস থেকে সাইন আউট করুন","இந்தச் சாதனத்திலிருந்து வெளியேறு","ఈ పరికరం నుండి సైన్ అవుట్","या फोनवरून साइन आउट करा","આ ફોનમાંથી સાઇન આઉટ કરો","ਇਸ ਫ਼ੋਨ ਤੋਂ ਸਾਈਨ ਆਊਟ ਕਰੋ","Cerrar sesión en este dispositivo","Sair deste dispositivo","Se déconnecter de cet appareil","تسجيل الخروج من هذا الجهاز","Keluar dari perangkat ini");
p("licenses","Open-Source Licenses","ओपन-सोर्स लाइसेंस","اوپن سورس لائسنس","ওপেন-সোর্স লাইসেন্স","திறந்த மூல உரிமங்கள்","ఓపెన్-సోర్స్ లైసెన్సులు","ओपन-सोर्स परवाने","ઓપન-સોર્સ લાઇસન્સ","ਓਪਨ-ਸੋਰਸ ਲਾਇਸੈਂਸ","Licencias de código abierto","Licenças de código aberto","Licences open-source","تراخيص المصادر المفتوحة","Lisensi Sumber Terbuka");
p("desc_licenses","whisper.cpp (MIT) & Noto Fonts (OFL)","whisper.cpp (MIT) और Noto Fonts (OFL)","whisper.cpp (MIT) اور Noto Fonts (OFL)","whisper.cpp (MIT) ও Noto Fonts (OFL)","whisper.cpp (MIT) & Noto Fonts (OFL)","whisper.cpp (MIT) & Noto Fonts (OFL)","whisper.cpp (MIT) & Noto Fonts (OFL)","whisper.cpp (MIT) & Noto Fonts (OFL)","whisper.cpp (MIT) & Noto Fonts (OFL)","whisper.cpp (MIT) y Noto Fonts (OFL)","whisper.cpp (MIT) e Noto Fonts (OFL)","whisper.cpp (MIT) et Noto Fonts (OFL)","whisper.cpp (MIT) و Noto Fonts (OFL)","whisper.cpp (MIT) & Noto Fonts (OFL)");
p("publisher_role","Publisher & Creator Studio","प्रकाशक और क्रिएटर स्टूडियो","پبلشر اور تخلیقی اسٹوڈیو","প্রকাশক ও ক্রিয়েটর স্টুডিও","வெளியீட்டாளர்","ప్రచురణకర్త","प्रकाशक आणि क्रिएटर स्टुडिओ","પ્રકાશક અને ક્રિએટર સ્ટુડિયો","ਪ੍ਰਕਾਸ਼ਕ","Editor y estudio creador","Editor e estúdio criador","Éditeur et studio créateur","الناشر والاستوديو","Penerbit & Studio Kreator");
p("info_legal","INFO & LEGAL","जानकारी और नियम","معلومات اور قانونی","তথ্য ও আইন","தகவல் & சட்டம்","సమాచారం & చట్టం","माहिती आणि कायदा","માહિતી અને કાયદો","ਜਾਣਕਾਰੀ ਤੇ ਕਾਨੂੰਨ","INFO Y LEGAL","INFO E LEGAL","INFO ET LÉGAL","معلومات وقانون","INFO & LEGAL");
p("preferences","PREFERENCES","पसंद","ترجیحات","পছন্দসমূহ","விருப்பங்கள்","ప్రాధాన్యతలు","प्राधान्ये","પસંદગીઓ","ਪਸੰਦਾਂ","PREFERENCIAS","PREFERÊNCIAS","PRÉFÉRENCES","التفضيلات","PREFERENSI");
p("session","SESSION","सेशन","سیشن","সেশন","அமர்வு","సెషన్","सेशन","સેશન","ਸੈਸ਼ਨ","SESIÓN","SESSÃO","SESSION","الجلسة","SESI");

    }

    // ---------- v4 full-language switch ----------
    public static java.util.Set<String> keys(){ return java.util.Collections.unmodifiableSet(S.keySet()); }
    public static String[] row(String k){ String[] r = S.get(k); return r == null ? null : r.clone(); }
    public static boolean isEnglish(){ return safeCurrent()==0; }
    public static boolean isHindi(){ return safeCurrent()==1; }
    private static final String[][] EN_HI = {
        {"Continue with Google","Google से आगे बढ़ो"},{"Smart Rescue backup ear","स्मार्ट रेस्क्यू बैकअप कान"},
        {"100% Own Agent","सौ प्रतिशत अपना एजेंट"},{"Auto Best Settings","ऑटो बेस्ट सेटिंग"},
        {"Final Enhance","आख़िरी सफ़ाई"},{"Session Report","सेशन रिपोर्ट"},
        {"Manager Panel","मैनेजर पैनल"},{"Support Inbox","सपोर्ट इनबॉक्स"},
        {"Support Team","सपोर्ट टीम"},{"Activate Premium","प्रीमियम चालू करो"},
        {"Owner Control Center","ओनर कंट्रोल सेंटर"},{"Owner Control","ओनर कंट्रोल"},
        {"Owner Guide","ओनर गाइड"},{"Owner PIN","ओनर पिन"},{"Forgot PIN","पिन भूल गया"},
        {"Audit Log","ऑडिट लॉग"},{"Reader mode","रीडर मोड"},{"Preview before keeping","पहले सुनकर रखो"},
        {"Studio line size","लाइन का साइज़"},{"App voice volume","ऐप की आवाज़ की ताक़त"},
        {"Mic mode","माइक मोड"},{"Mic ting","माइक टिंग"},{"Take all remaining","बाकी सारा एक लाइन"},
        {"Safe cleanup","सुरक्षित सफ़ाई"},{"Fix numbers","नंबर शब्दों में बदलो"},
        {"Lock anyway","फिर भी लॉक करो"},{"Join style","जोड़ने का स्टाइल"},
        {"Tight Shorts","टाइट शॉर्ट्स"},{"Cinematic","सिनेमैटिक"},{"Podcast","पॉडकास्ट"},
        {"Natural","नैचुरल"},{"Tight","टाइट"},{"Powerful","ताक़तवर"},{"Light","हल्का"},
        {"Enhanced","साफ़ की हुई"},{"Raw","कच्ची"},{"raw","कच्ची"},{"Noise","शोर"},{"Silence","खाली जगह"},
        {"Maintenance","मेंटेनेंस"},{"Sign-ups","नए अकाउंट"},{"Users","यूज़र"},{"Managers","मैनेजर"},
        {"Manager","मैनेजर"},{"Ads","विज्ञापन"},{"Version","वर्ज़न"},{"Publisher","प्रकाशक"},
        {"Practice","प्रैक्टिस"},{"Exit","बाहर"},{"Line","लाइन"},{"Lines","लाइनें"},
        {"Hold","होल्ड"},{"Tap","टैप"},{"Ting","टिंग"},{"ON","चालू"},{"OFF","बंद"},
        {"Normal","सामान्य"},{"Big","बड़ा"},{"Huge","बहुत बड़ा"},{"Premium","प्रीमियम"},
        {"Lifetime","हमेशा के लिए"},{"month","महीना"},{"Team","टीम"},{"User","यूज़र"},
        {"Owner","मालिक"},{"Free","फ्री"},{"sec","सेकंड"},{"Undo","वापस लाओ"},
        {"Yes","हाँ"},{"No","नहीं"},{"Listen","सुनो"},{"Retry","फिर कोशिश"},
        {"Something went wrong","कुछ गड़बड़ हुई"},{"Start","शुरू करो"},
        {"Customer email","ग्राहक का ईमेल"},{"Manager email","मैनेजर का ईमेल"},
        {"Word check","शब्द जाँच"},{"Export pack ready","एक्सपोर्ट पैक तैयार है"},
        {"Downloaded","डाउनलोड हो गया"},{"Downloads folder","डाउनलोड फोल्डर"},
        {"Premium activated","प्रीमियम चालू हो गया"},{"Lifetime Premium","हमेशा का प्रीमियम"},
        {"Mic ready","माइक तैयार है"},{"Google setup finishing — email sign-up works","गूगल सेटअप पूरा हो रहा है, ईमेल से अकाउंट बनाओ"},
        {"Share voice-over","वॉइस-ओवर शेयर करो"},{"days left","दिन बाकी"}
    };
    private static final java.util.regex.Pattern[] EN_HI_PATTERNS;
    private static final String[] EN_HI_REPL;
    static {
        java.util.List<String[]> sorted = new java.util.ArrayList<>(java.util.Arrays.asList(EN_HI));
        java.util.Collections.sort(sorted, (a, b) -> Integer.compare(b[0].length(), a[0].length()));
        EN_HI_PATTERNS = new java.util.regex.Pattern[sorted.size()];
        EN_HI_REPL = new String[sorted.size()];
        for (int i = 0; i < sorted.size(); i++) {
            String src = sorted.get(i)[0];
            // Word-boundary anchor when edge chars are ASCII word characters so
            // "sec"/"ON"/"No"/"raw"/"Line"/"Manager" never corrupt inside other words.
            String pre = Character.isLetterOrDigit(src.charAt(0)) ? "\\b" : "";
            String post = Character.isLetterOrDigit(src.charAt(src.length() - 1)) ? "\\b" : "";
            EN_HI_PATTERNS[i] = java.util.regex.Pattern.compile(pre + java.util.regex.Pattern.quote(src) + post);
            EN_HI_REPL[i] = java.util.regex.Matcher.quoteReplacement(sorted.get(i)[1]);
        }
    }

    /** Transform a composed UI/guidance string into the selected language.
     *  English: every Hindi phrase -> English, remaining Devanagari stripped.
     *  Hindi: known English UI phrases -> Hindi (word-bounded, longest-first).
     *  Marathi: NEVER strip Devanagari (Marathi uses Devanagari script!). */
    public static String ui(String s){
        if(s==null) return "";
        String out=s;
        int c = safeCurrent();
        if(c==1){
            for(int i=0;i<EN_HI_PATTERNS.length;i++)
                out=EN_HI_PATTERNS[i].matcher(out).replaceAll(EN_HI_REPL[i]);
            out=dedupeSlash(out,true);
            out=dedupeLines(out);
            return out.trim();
        }
        // Keep Marathi Devanagari intact! Only run legacy HI->EN cleanup on non-Marathi.
        if(c==6){
            out=dedupeSlash(out,true);
            out=dedupeLines(out);
            return out.trim();
        }
        // English and other languages: translate Hindi phrases longest-first
        for(String k: Phrases.KEYS_BY_LENGTH){
            if(out.indexOf(k)>=0) out=out.replace(k,Phrases.HI_EN.get(k));
        }
        out=out.replaceAll("[\\u0900-\\u097F]+","");
        out=dedupeSlash(out,false);
        out=dedupeLines(out);
        out=out.replaceAll("[ \\t]{2,}"," ").replaceAll(" +\\n","\n").replaceAll("\\n +","\n");
        // Preserve leading minus before digits (e.g. "-14 LUFS").
        out=out.replaceAll("^([/–—:,. ]+|-(?!\\d))+","").trim();
        return out;
    }
    private static String dedupeSlash(String s, boolean hindi){
        String[] lines=s.split("\n",-1);
        StringBuilder sb=new StringBuilder();
        for(int i=0;i<lines.length;i++){
            String line=lines[i];
            if(line.contains(" / ")){
                String[] parts=line.split(" / ");
                java.util.List<String> keep=new java.util.ArrayList<>();
                for(String part:parts){
                    String t=part.trim();
                    if(t.isEmpty()) continue;
                    boolean dup=false;
                    for(String k:keep) if(k.equalsIgnoreCase(t)) dup=true;
                    if(!dup) keep.add(t);
                }
                // Drop opposite-language side ONLY for bilingual pairs (one Devanagari, one non-Devanagari).
                if(keep.size()==2){
                    boolean firstDev=keep.get(0).matches(".*[\\u0900-\\u097F].*");
                    boolean secondDev=keep.get(1).matches(".*[\\u0900-\\u097F].*");
                    if(hindi && !firstDev && secondDev) keep=java.util.Arrays.asList(keep.get(1));
                    else if(!hindi && firstDev && !secondDev) keep=java.util.Arrays.asList(keep.get(1));
                    else if(hindi && firstDev && !secondDev) keep=java.util.Arrays.asList(keep.get(0));
                    else if(!hindi && !firstDev && secondDev) keep=java.util.Arrays.asList(keep.get(0));
                }
                line=android.text.TextUtils.join(" / ",keep);
            }
            if(i>0) sb.append("\n");
            sb.append(line);
        }
        return sb.toString();
    }
    private static String dedupeLines(String s){
        String[] lines=s.split("\n",-1);
        StringBuilder sb=new StringBuilder(); String prev=null;
        for(String line:lines){
            String t=line.trim();
            if(t.equals(prev) && !t.isEmpty()) continue;
            if(sb.length()>0) sb.append("\n");
            sb.append(line); prev=t;
        }
        return sb.toString();
    }
}
