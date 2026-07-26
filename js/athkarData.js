// مكتبة الأذكار الموثوقة والمجموعات الجاهزة
const ATHKAR_LIBRARY = [
  {
    id: "subhanallah",
    text: "سُبْحَانَ اللَّهِ",
    transliteration: "Subhan Allah",
    virtue: "تُغرس لك بها شجرة في الجنة، وهي أحب الكلام إلى الله.",
    category: "تسبيح",
    defaultTarget: 33
  },
  {
    id: "alhamdulillah",
    text: "الْحَمْدُ لِلَّهِ",
    transliteration: "Alhamdulillah",
    virtue: "تملأ الميزان بالخيرات والبركات يوم القيامة.",
    category: "تحميد",
    defaultTarget: 33
  },
  {
    id: "allahuakbar",
    text: "اللَّهُ أَكْبَرُ",
    transliteration: "Allahu Akbar",
    virtue: "تكبير الله يعظم أجره ويمحو السيئات.",
    category: "تكبير",
    defaultTarget: 33
  },
  {
    id: "lailahaillallah",
    text: "لا إِلَهَ إِلا اللَّهُ",
    transliteration: "La ilaha illallah",
    virtue: "أفضل الذكر، ومفتاح الجنة وعروة وثقى.",
    category: "تهليل",
    defaultTarget: 100
  },
  {
    id: "astaghfirullah",
    text: "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
    transliteration: "Astaghfirullah wa atubu ilayh",
    virtue: "من لزم الاستغفار جعل الله له من كل ضيق مخرجاً ومن كل هم فرجاً.",
    category: "استغفار",
    defaultTarget: 100
  },
  {
    id: "salawat",
    text: "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
    transliteration: "Allahumma salli wa sallim 'ala nabiyyina Muhammad",
    virtue: "من صلى عليّ واحدة صلى الله عليه بها عشراً ونال شفاعة النبي.",
    category: "الصلاة على النبي",
    defaultTarget: 100
  },
  {
    id: "hawqala",
    text: "لا حَوْلَ وَلا قُوَّةَ إِلاَّ بِاللَّهِ",
    transliteration: "La hawla wa la quwwata illa billah",
    virtue: "كنز من كنوز الجنة ودواء لدفع 99 باباً من الهم والحزن.",
    category: "حوقلة",
    defaultTarget: 33
  },
  {
    id: "subhanallah_wabihamdihi",
    text: "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
    transliteration: "SubhanAllah wabi-hamdihi, SubhanAllah al-'Azheem",
    virtue: "كلمتان خفيفتان على اللسان، ثقيلتان في الميزان، حبيبتان إلى الرحمن.",
    category: "تسبيح",
    defaultTarget: 100
  },
  {
    id: "tawheed_full",
    text: "لا إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لا شَرِيكَ لَهُ، لَهُ المُلْكُ وَلَهُ الحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
    transliteration: "La ilaha illallah wahdahu la shareeka lah...",
    virtue: "من قالها 100 مرة كانت له عدل 10 رقاب وكتبت له 100 حسنة ومحيت عنه 100 سيئة.",
    category: "تهليل",
    defaultTarget: 100
  },
  {
    id: "hasbiyallah",
    text: "حَسْبِيَ اللَّهُ وَنِعْمَ الْوَكِيلُ",
    transliteration: "Hasbiyallahu wa ni'mal wakeel",
    virtue: "أمان للمؤمن عند النائبات وتفويض كامل لله تعالى.",
    category: "توكل",
    defaultTarget: 33
  },
  {
    id: "sayyid_astaghfar",
    text: "اللَّهُمَّ أَنْتَ رَبِّي لا إِلَهَ إِلا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لا يَغْفِرُ الذُّنُوبَ إِلا أَنْتَ",
    transliteration: "Sayyid al-Istighfar",
    virtue: "سيد الاستغفار؛ من قالها موقناً بها فمات من ليلته أو يومه دخل الجنة.",
    category: "استغفار",
    defaultTarget: 3
  },
  {
    id: "bismillah_yadur",
    text: "بِسْمِ اللَّهِ الَّذِي لا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الأَرْضِ وَلا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
    transliteration: "Bismillah illadhi la yadurru ma'asmihi shay'un...",
    virtue: "لم يضره شيء حتى يصبح أو يمسي.",
    category: "أذكار الصباح والمساء",
    defaultTarget: 3
  },
  {
    id: "raditu_billah",
    text: "رَضِيتُ بِاللَّهِ رَبًّـاً وَبِالإِسْلاَمِ دِيناً وَبِمُحَمَّـدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيّـاً",
    transliteration: "Raditu billahi Rabban wa bil-Islami deenan...",
    virtue: "كان حقاً على الله أن يرضيه يوم القيامة.",
    category: "أذكار الصباح والمساء",
    defaultTarget: 3
  },
  {
    id: "ya_hayyu_ya_qayyoom",
    text: "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ",
    transliteration: "Ya Hayyu Ya Qayyoom birahmatika astagheeth...",
    virtue: "دعاء الكرب وتفويض الأمر الحي القيوم.",
    category: "أذكار الصباح والمساء",
    defaultTarget: 3
  },
  {
    id: "subhanallah_adada_khalqihi",
    text: "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ",
    transliteration: "SubhanAllah wa bihamdihi adada khalqihi...",
    virtue: "تزن أجر ساعات طويلة من الذكر.",
    category: "تسبيح",
    defaultTarget: 3
  },
  {
    id: "ayat_alkursi",
    text: "اللَّهُ لا إِلَهَ إِلاَّ هُوَ الْحَيُّ الْقَيُّومُ لا تَأْخُذُهُ سِنَةٌ وَلا نَوْمٌ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الأَرْضِ مَن ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلاَّ بِإِذْنِهِ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ وَلا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلاَّ بِمَا شَاء وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالأَرْضَ وَلا يَؤُودُهُ حِفْظُهُمَا وَهُوَ الْعَلِيُّ الْعَظِيمُ",
    transliteration: "Ayat al-Kursi",
    virtue: "أعظم آية في كتاب الله، حفظ من الشيطان والجن.",
    category: "قرآن",
    defaultTarget: 1
  },
  {
    id: "surat_ikhlas",
    text: "قُلْ هُوَ اللَّهُ أَحَدٌ ﴿١﴾ اللَّهُ الصَّمَدُ ﴿٢﴾ لَمْ يَلِدْ وَلَمْ يُولَدْ ﴿٣﴾ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ ﴿٤﴾",
    transliteration: "Surat Al-Ikhlas",
    virtue: "تعدل ثلث القرآن الكريم.",
    category: "قرآن",
    defaultTarget: 3
  },
  {
    id: "surat_falaq",
    text: "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ﴿١﴾ مِن شَرِّ مَا خَلَقَ ﴿٢﴾ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ﴿٣﴾ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ﴿٤﴾ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ ﴿٥﴾",
    transliteration: "Surat Al-Falaq",
    virtue: "الحصن الحصين من الحسد والعين والشرور.",
    category: "قرآن",
    defaultTarget: 3
  },
  {
    id: "surat_nas",
    text: "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ﴿١﴾ مَلِكِ النَّاسِ ﴿٢﴾ إِلَهِ النَّاسِ ﴿٣﴾ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ﴿٤﴾ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ﴿٥﴾ مِنَ الْجِنَّةِ وَالنَّاسِ ﴿٦﴾",
    transliteration: "Surat An-Nas",
    virtue: "الوقاية من وسواس الشياطين والناس.",
    category: "قرآن",
    defaultTarget: 3
  },
  {
    id: "aouthu_bikalimatillah",
    text: "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
    transliteration: "A'udhu bikalimatillahi at-tammati min sharri ma khalaq",
    virtue: "من قالها في مكان لم يضره شيء حتى يرتعل منه.",
    category: "استعاذة",
    defaultTarget: 3
  },
  {
    id: "la_ilaha_illa_anta_subhanaka",
    text: "لا إِلَهَ إِلاَّ أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
    transliteration: "La ilaha illa anta subhanaka inni kuntu min adh-dhalimeen",
    virtue: "دعوة ذي النون في بطن الحوت؛ ما دعا بها مسلم في شيء قط إلا استجاب الله له.",
    category: "دعاء وتفرج كرب",
    defaultTarget: 40
  }
];

// مجموعات الأذكار الجاهزة
const PRESET_GROUPS = [
  {
    id: "preset_post_prayer",
    title: "أذكار دبر الصلاة",
    icon: "🕌",
    description: "التسبيح والتحميد والتكبير بعد الصلاة المكتوبة (33 - 33 - 33 - 1)",
    isPreset: true,
    items: [
      { id: "subhanallah", text: "سُبْحَانَ اللَّهِ", target: 33 },
      { id: "alhamdulillah", text: "الْحَمْدُ لِلَّهِ", target: 33 },
      { id: "allahuakbar", text: "اللَّهُ أَكْبَرُ", target: 33 },
      { id: "tawheed_full", text: "لا إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لا شَرِيكَ لَهُ، لَهُ المُلْكُ وَلَهُ الحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ", target: 1 }
    ]
  },
  {
    id: "preset_morning",
    title: "أذكار الصباح",
    icon: "🌅",
    description: "الأذكار المستحبة بعد صلاة الفجر إلى طلوع الشمس",
    isPreset: true,
    items: [
      { id: "ayat_alkursi", text: "آية الكرسي", target: 1 },
      { id: "surat_ikhlas", text: "سورة الإخلاص", target: 3 },
      { id: "surat_falaq", text: "سورة الفلق", target: 3 },
      { id: "surat_nas", text: "سورة الناس", target: 3 },
      { id: "bismillah_yadur", text: "بِسْمِ اللَّهِ الَّذِي لا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ...", target: 3 },
      { id: "raditu_billah", text: "رَضِيتُ بِاللَّهِ رَبًّـاً وَبِالإِسْلاَمِ دِيناً...", target: 3 },
      { id: "ya_hayyu_ya_qayyoom", text: "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ...", target: 3 },
      { id: "subhanallah_adada_khalqihi", text: "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ عَدَدَ خَلْقِهِ...", target: 3 },
      { id: "subhanallah_wabihamdihi", text: "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", target: 100 },
      { id: "astaghfirullah", text: "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ", target: 100 }
    ]
  },
  {
    id: "preset_evening",
    title: "أذكار المساء",
    icon: "🌙",
    description: "الأذكار المستحبة من بعد العصر إلى المغرب أو الليل",
    isPreset: true,
    items: [
      { id: "ayat_alkursi", text: "آية الكرسي", target: 1 },
      { id: "surat_ikhlas", text: "سورة الإخلاص", target: 3 },
      { id: "surat_falaq", text: "سورة الفلق", target: 3 },
      { id: "surat_nas", text: "سورة الناس", target: 3 },
      { id: "bismillah_yadur", text: "بِسْمِ اللَّهِ الَّذِي لا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ...", target: 3 },
      { id: "aouthu_bikalimatillah", text: "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ", target: 3 },
      { id: "raditu_billah", text: "رَضِيتُ بِاللَّهِ رَبًّـاً وَبِالإِسْلاَمِ دِيناً...", target: 3 },
      { id: "subhanallah_wabihamdihi", text: "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", target: 100 },
      { id: "tawheed_full", text: "لا إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لا شَرِيكَ لَهُ...", target: 10 }
    ]
  },
  {
    id: "preset_sleep",
    title: "أذكار النوم",
    icon: "✨",
    description: "تحصين النفس والهدوء قبل النوم",
    isPreset: true,
    items: [
      { id: "ayat_alkursi", text: "آية الكرسي", target: 1 },
      { id: "surat_ikhlas", text: "سورة الإخلاص", target: 3 },
      { id: "surat_falaq", text: "سورة الفلق", target: 3 },
      { id: "surat_nas", text: "سورة الناس", target: 3 },
      { id: "subhanallah", text: "سُبْحَانَ اللَّهِ", target: 33 },
      { id: "alhamdulillah", text: "الْحَمْدُ لِلَّهِ", target: 33 },
      { id: "allahuakbar", text: "اللَّهُ أَكْبَرُ", target: 34 }
    ]
  },
  {
    id: "preset_istighfar",
    title: "ورد الاستغفار والتوبة",
    icon: "📿",
    description: "ورد تفريج الهموم وجلب الرزق ومحو الذنوب",
    isPreset: true,
    items: [
      { id: "sayyid_astaghfar", text: "سيد الاستغفار (اللَّهُمَّ أَنْتَ رَبِّي...)", target: 3 },
      { id: "astaghfirullah", text: "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ", target: 100 },
      { id: "la_ilaha_illa_anta_subhanaka", text: "لا إِلَهَ إِلاَّ أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ", target: 40 }
    ]
  },
  {
    id: "preset_salawat",
    title: "ورد الصلاة على النبي",
    icon: "💚",
    description: "إهداء الصلاة والسلام على رسول الله ﷺ",
    isPreset: true,
    items: [
      { id: "salawat", text: "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ", target: 100 }
    ]
  }
];
