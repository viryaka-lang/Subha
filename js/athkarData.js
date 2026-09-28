// مكتبة الأذكار الموثوقة والمجموعات الجاهزة
// ملاحظة: عناصر المجموعات الجاهزة تشير إلى المكتبة عبر المعرّف (id) فقط،
// ويُستخرج النص والفضل والتصنيف من المكتبة عند العرض.
const ATHKAR_LIBRARY = [
  {
    id: "subhanallah",
    text: "سُبْحَانَ اللَّهِ",
    transliteration: "Subhan Allah",
    virtue: "من أحب الكلام إلى الله، ويُغرس لقائلها غرس في الجنة.",
    category: "تسبيح",
    defaultTarget: 33
  },
  {
    id: "alhamdulillah",
    text: "الْحَمْدُ لِلَّهِ",
    transliteration: "Alhamdulillah",
    virtue: "والحمد لله تملأ الميزان.",
    category: "تحميد",
    defaultTarget: 33
  },
  {
    id: "allahuakbar",
    text: "اللَّهُ أَكْبَرُ",
    transliteration: "Allahu Akbar",
    virtue: "من أحب الكلام إلى الله: سبحان الله، والحمد لله، ولا إله إلا الله، والله أكبر.",
    category: "تكبير",
    defaultTarget: 33
  },
  {
    id: "lailahaillallah",
    text: "لَا إِلَهَ إِلَّا اللَّهُ",
    transliteration: "La ilaha illallah",
    virtue: "أفضل الذكر لا إله إلا الله، وهي كلمة التوحيد.",
    category: "تهليل",
    defaultTarget: 100
  },
  {
    id: "astaghfirullah",
    text: "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
    transliteration: "Astaghfirullah wa atubu ilayh",
    virtue: "من لزم الاستغفار جعل الله له من كل ضيق مخرجاً، ومن كل هم فرجاً، ورزقه من حيث لا يحتسب.",
    category: "استغفار",
    defaultTarget: 100
  },
  {
    id: "salawat",
    text: "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
    transliteration: "Allahumma salli wa sallim 'ala nabiyyina Muhammad",
    virtue: "من صلى عليّ صلاة واحدة صلى الله عليه بها عشراً.",
    category: "الصلاة على النبي",
    defaultTarget: 100
  },
  {
    id: "hawqala",
    text: "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
    transliteration: "La hawla wa la quwwata illa billah",
    virtue: "كنز من كنوز الجنة.",
    category: "حوقلة",
    defaultTarget: 33
  },
  {
    id: "subhanallah_wabihamdih",
    text: "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
    transliteration: "SubhanAllahi wa bihamdih",
    virtue: "من قالها مائة مرة حين يصبح وحين يمسي لم يأتِ أحد يوم القيامة بأفضل مما جاء به إلا أحد قال مثل ما قال أو زاد عليه.",
    category: "تسبيح",
    defaultTarget: 100
  },
  {
    id: "subhanallah_wabihamdihi",
    text: "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
    transliteration: "SubhanAllah wabi-hamdihi, SubhanAllah al-'Azheem",
    virtue: "كلمتان خفيفتان على اللسان، ثقيلتان في الميزان، حبيبتان إلى الرحمن.",
    category: "تسبيح",
    defaultTarget: 100
  },
  {
    id: "tawheed_full",
    text: "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
    transliteration: "La ilaha illallah wahdahu la shareeka lah...",
    virtue: "من قالها مائة مرة كانت له عدل عشر رقاب، وكُتبت له مائة حسنة، ومُحيت عنه مائة سيئة، وكانت له حرزاً من الشيطان يومه ذلك.",
    category: "تهليل",
    defaultTarget: 100
  },
  {
    id: "hasbiyallah",
    text: "حَسْبِيَ اللَّهُ وَنِعْمَ الْوَكِيلُ",
    transliteration: "Hasbiyallahu wa ni'mal wakeel",
    virtue: "قالها إبراهيم عليه السلام حين أُلقي في النار، وقالها محمد ﷺ حين قيل له: إن الناس قد جمعوا لكم.",
    category: "توكل",
    defaultTarget: 33
  },
  {
    id: "sayyid_astaghfar",
    title: "سيد الاستغفار",
    text: "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
    transliteration: "Sayyid al-Istighfar",
    virtue: "سيد الاستغفار؛ من قالها موقناً بها فمات من يومه أو ليلته دخل الجنة.",
    category: "استغفار",
    defaultTarget: 1
  },
  {
    id: "bismillah_yadur",
    text: "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
    transliteration: "Bismillah illadhi la yadurru ma'asmihi shay'un...",
    virtue: "من قالها ثلاث مرات لم يضره شيء حتى يصبح أو يمسي.",
    category: "أذكار الصباح والمساء",
    defaultTarget: 3
  },
  {
    id: "raditu_billah",
    text: "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا",
    transliteration: "Raditu billahi Rabban wa bil-Islami deenan...",
    virtue: "كان حقاً على الله أن يرضيه يوم القيامة.",
    category: "أذكار الصباح والمساء",
    defaultTarget: 3
  },
  {
    id: "ya_hayyu_ya_qayyoom",
    text: "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ، وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ",
    transliteration: "Ya Hayyu Ya Qayyoom birahmatika astagheeth...",
    virtue: "أوصى بها النبي ﷺ فاطمة رضي الله عنها أن تقولها إذا أصبحت وإذا أمست.",
    category: "أذكار الصباح والمساء",
    defaultTarget: 3
  },
  {
    id: "subhanallah_adada_khalqihi",
    text: "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ",
    transliteration: "SubhanAllah wa bihamdihi adada khalqihi...",
    virtue: "أربع كلمات ثلاث مرات، لو وُزنت بما قيل من الذكر منذ الصباح لوزنته.",
    category: "تسبيح",
    defaultTarget: 3
  },
  {
    id: "ayat_alkursi",
    title: "آية الكرسي",
    text: "اللَّهُ لا إِلَهَ إِلاَّ هُوَ الْحَيُّ الْقَيُّومُ لا تَأْخُذُهُ سِنَةٌ وَلا نَوْمٌ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الأَرْضِ مَن ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلاَّ بِإِذْنِهِ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ وَلا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلاَّ بِمَا شَاء وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالأَرْضَ وَلا يَؤُودُهُ حِفْظُهُمَا وَهُوَ الْعَلِيُّ الْعَظِيمُ",
    transliteration: "Ayat al-Kursi",
    virtue: "أعظم آية في كتاب الله؛ من قرأها لم يزل عليه من الله حافظ، ولا يقربه شيطان حتى يصبح.",
    category: "قرآن",
    defaultTarget: 1
  },
  {
    id: "surat_ikhlas",
    title: "سورة الإخلاص",
    text: "قُلْ هُوَ اللَّهُ أَحَدٌ ﴿١﴾ اللَّهُ الصَّمَدُ ﴿٢﴾ لَمْ يَلِدْ وَلَمْ يُولَدْ ﴿٣﴾ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ ﴿٤﴾",
    transliteration: "Surat Al-Ikhlas",
    virtue: "تعدل ثلث القرآن، ومع المعوذتين ثلاثاً صباحاً ومساءً تكفيك من كل شيء.",
    category: "قرآن",
    defaultTarget: 3
  },
  {
    id: "surat_falaq",
    title: "سورة الفلق",
    text: "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ﴿١﴾ مِن شَرِّ مَا خَلَقَ ﴿٢﴾ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ﴿٣﴾ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ﴿٤﴾ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ ﴿٥﴾",
    transliteration: "Surat Al-Falaq",
    virtue: "المعوذتان: ما تعوّذ متعوّذ بمثلهما، وتكفيان مع الإخلاص من كل شيء.",
    category: "قرآن",
    defaultTarget: 3
  },
  {
    id: "surat_nas",
    title: "سورة الناس",
    text: "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ﴿١﴾ مَلِكِ النَّاسِ ﴿٢﴾ إِلَهِ النَّاسِ ﴿٣﴾ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ﴿٤﴾ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ﴿٥﴾ مِنَ الْجِنَّةِ وَالنَّاسِ ﴿٦﴾",
    transliteration: "Surat An-Nas",
    virtue: "المعوذتان: ما تعوّذ متعوّذ بمثلهما، وتكفيان مع الإخلاص من كل شيء.",
    category: "قرآن",
    defaultTarget: 3
  },
  {
    id: "aouthu_bikalimatillah",
    text: "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
    transliteration: "A'udhu bikalimatillahi at-tammati min sharri ma khalaq",
    virtue: "من نزل منزلاً فقالها لم يضره شيء حتى يرتحل منه.",
    category: "استعاذة",
    defaultTarget: 3
  },
  {
    id: "la_ilaha_illa_anta_subhanaka",
    text: "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
    transliteration: "La ilaha illa anta subhanaka inni kuntu min adh-dhalimeen",
    virtue: "دعوة ذي النون في بطن الحوت؛ لم يدعُ بها مسلم في شيء قط إلا استجاب الله له.",
    category: "دعاء وتفريج كرب",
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
      { id: "subhanallah", target: 33 },
      { id: "alhamdulillah", target: 33 },
      { id: "allahuakbar", target: 33 },
      { id: "tawheed_full", target: 1 }
    ]
  },
  {
    id: "preset_morning",
    title: "أذكار الصباح",
    icon: "🌅",
    description: "الأذكار المستحبة بعد صلاة الفجر إلى طلوع الشمس",
    isPreset: true,
    items: [
      { id: "ayat_alkursi", target: 1 },
      { id: "surat_ikhlas", target: 3 },
      { id: "surat_falaq", target: 3 },
      { id: "surat_nas", target: 3 },
      { id: "sayyid_astaghfar", target: 1 },
      { id: "bismillah_yadur", target: 3 },
      { id: "raditu_billah", target: 3 },
      { id: "ya_hayyu_ya_qayyoom", target: 3 },
      { id: "subhanallah_adada_khalqihi", target: 3 },
      { id: "subhanallah_wabihamdih", target: 100 },
      { id: "astaghfirullah", target: 100 }
    ]
  },
  {
    id: "preset_evening",
    title: "أذكار المساء",
    icon: "🌙",
    description: "الأذكار المستحبة من بعد العصر إلى المغرب أو الليل",
    isPreset: true,
    items: [
      { id: "ayat_alkursi", target: 1 },
      { id: "surat_ikhlas", target: 3 },
      { id: "surat_falaq", target: 3 },
      { id: "surat_nas", target: 3 },
      { id: "sayyid_astaghfar", target: 1 },
      { id: "bismillah_yadur", target: 3 },
      { id: "aouthu_bikalimatillah", target: 3 },
      { id: "raditu_billah", target: 3 },
      { id: "ya_hayyu_ya_qayyoom", target: 3 },
      { id: "subhanallah_wabihamdih", target: 100 },
      { id: "tawheed_full", target: 10 }
    ]
  },
  {
    id: "preset_sleep",
    title: "أذكار النوم",
    icon: "✨",
    description: "تحصين النفس والهدوء قبل النوم",
    isPreset: true,
    items: [
      { id: "ayat_alkursi", target: 1 },
      { id: "surat_ikhlas", target: 3 },
      { id: "surat_falaq", target: 3 },
      { id: "surat_nas", target: 3 },
      { id: "subhanallah", target: 33 },
      { id: "alhamdulillah", target: 33 },
      { id: "allahuakbar", target: 34 }
    ]
  },
  {
    id: "preset_istighfar",
    title: "ورد الاستغفار والتوبة",
    icon: "📿",
    description: "ورد تفريج الهموم وجلب الرزق ومحو الذنوب",
    isPreset: true,
    items: [
      { id: "sayyid_astaghfar", target: 3 },
      { id: "astaghfirullah", target: 100 },
      { id: "la_ilaha_illa_anta_subhanaka", target: 40 }
    ]
  },
  {
    id: "preset_salawat",
    title: "ورد الصلاة على النبي",
    icon: "💚",
    description: "إهداء الصلاة والسلام على رسول الله ﷺ",
    isPreset: true,
    items: [
      { id: "salawat", target: 100 }
    ]
  }
];
