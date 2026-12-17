package com.example.data

import com.example.data.model.AdhkarCategory
import com.example.data.model.DhikrItem

/** Offline adhkar and supplications. All items carry a source. */
object AdhkarCatalog {
  val all: List<DhikrItem> = listOf(
    // أدعية الاستفتاح
    DhikrItem(
      id = "opening_1",
      category = AdhkarCategory.OPENING,
      textAr = "سبحانك اللهم وبحمدك، وتبارك اسمك، وتعالى جدك، ولا إله غيرك.",
      sourceAr = "رواه أبو داود والترمذي",
    ),
    DhikrItem(
      id = "opening_2",
      category = AdhkarCategory.OPENING,
      textAr = "اللهم باعد بيني وبين خطاياي كما باعدت بين المشرق والمغرب، اللهم نقني من خطاياي كما ينقى الثوب الأبيض من الدنس، اللهم اغسلني من خطاياي بالماء والثلج والبرد.",
      sourceAr = "رواه البخاري ومسلم",
    ),
    DhikrItem(
      id = "opening_3",
      category = AdhkarCategory.OPENING,
      textAr = "الله أكبر كبيرا، والحمد لله كثيرا، وسبحان الله بكرة وأصيلا.",
      sourceAr = "رواه مسلم",
    ),

    // أذكار الصباح
    DhikrItem(
      id = "morning_1",
      category = AdhkarCategory.MORNING,
      textAr = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
      sourceAr = "سورة البقرة: 255",
    ),
    DhikrItem(
      id = "morning_2",
      category = AdhkarCategory.MORNING,
      textAr = "أصبحنا وأصبح الملك لله، والحمد لله، لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير، رب أسألك خير ما في هذا اليوم وخير ما بعده، وأعوذ بك من شر ما في هذا اليوم وشر ما بعده، رب أعوذ بك من الكسل وسوء الكبر، رب أعوذ بك من عذاب في النار وعذاب في القبر.",
      sourceAr = "رواه مسلم",
    ),
    DhikrItem(
      id = "morning_3",
      category = AdhkarCategory.MORNING,
      textAr = "اللهم بك أصبحنا، وبك أمسينا، وبك نحيا، وبك نموت، وإليك المصير.",
      sourceAr = "رواه الترمذي",
    ),
    DhikrItem(
      id = "morning_4",
      category = AdhkarCategory.MORNING,
      textAr = "اللهم أنت ربي لا إله إلا أنت، خلقتني وأنا عبدك، وأنا على عهدك ووعدك ما استطعت، أعوذ بك من شر ما صنعت، أبوء لك بنعمتك علي وأبوء بذنبي، فاغفر لي فإنه لا يغفر الذنوب إلا أنت.",
      sourceAr = "سيد الاستغفار — رواه البخاري",
    ),
    DhikrItem(
      id = "morning_5",
      category = AdhkarCategory.MORNING,
      textAr = "اللهم إني أصبحت أشهدك وأشهد حملة عرشك وملائكتك وجميع خلقك أنك أنت الله لا إله إلا أنت وحدك لا شريك لك، وأن محمدا عبدك ورسولك.",
      repeat = 4,
      sourceAr = "رواه أبو داود",
    ),
    DhikrItem(
      id = "morning_6",
      category = AdhkarCategory.MORNING,
      textAr = "رضيت بالله ربا، وبالإسلام دينا، وبمحمد صلى الله عليه وسلم نبيا.",
      repeat = 3,
      sourceAr = "رواه أبو داود",
    ),
    DhikrItem(
      id = "morning_7",
      category = AdhkarCategory.MORNING,
      textAr = "بسم الله الذي لا يضر مع اسمه شيء في الأرض ولا في السماء وهو السميع العليم.",
      repeat = 3,
      sourceAr = "رواه أبو داود والترمذي",
    ),
    DhikrItem(
      id = "morning_8",
      category = AdhkarCategory.MORNING,
      textAr = "سبحان الله وبحمده.",
      repeat = 100,
      sourceAr = "رواه مسلم",
    ),
    DhikrItem(
      id = "morning_9",
      category = AdhkarCategory.MORNING,
      textAr = "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير.",
      repeat = 10,
      sourceAr = "رواه الترمذي",
    ),
    DhikrItem(
      id = "morning_10",
      category = AdhkarCategory.MORNING,
      textAr = "حسبي الله لا إله إلا هو، عليه توكلت، وهو رب العرش العظيم.",
      repeat = 7,
      sourceAr = "رواه أبو داود",
    ),

    // أذكار المساء
    DhikrItem(
      id = "evening_1",
      category = AdhkarCategory.EVENING,
      textAr = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
      sourceAr = "سورة البقرة: 255",
    ),
    DhikrItem(
      id = "evening_2",
      category = AdhkarCategory.EVENING,
      textAr = "أمسينا وأمسى الملك لله، والحمد لله، لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير، رب أسألك خير ما في هذه الليلة وخير ما بعدها، وأعوذ بك من شر ما في هذه الليلة وشر ما بعدها، رب أعوذ بك من الكسل وسوء الكبر، رب أعوذ بك من عذاب في النار وعذاب في القبر.",
      sourceAr = "رواه مسلم",
    ),
    DhikrItem(
      id = "evening_3",
      category = AdhkarCategory.EVENING,
      textAr = "اللهم بك أمسينا، وبك أصبحنا، وبك نحيا، وبك نموت، وإليك المصير.",
      sourceAr = "رواه الترمذي",
    ),
    DhikrItem(
      id = "evening_4",
      category = AdhkarCategory.EVENING,
      textAr = "اللهم أنت ربي لا إله إلا أنت، خلقتني وأنا عبدك، وأنا على عهدك ووعدك ما استطعت، أعوذ بك من شر ما صنعت، أبوء لك بنعمتك علي وأبوء بذنبي، فاغفر لي فإنه لا يغفر الذنوب إلا أنت.",
      sourceAr = "سيد الاستغفار — رواه البخاري",
    ),
    DhikrItem(
      id = "evening_5",
      category = AdhkarCategory.EVENING,
      textAr = "اللهم إني أمسيت أشهدك وأشهد حملة عرشك وملائكتك وجميع خلقك أنك أنت الله لا إله إلا أنت وحدك لا شريك لك، وأن محمدا عبدك ورسولك.",
      repeat = 4,
      sourceAr = "رواه أبو داود",
    ),
    DhikrItem(
      id = "evening_6",
      category = AdhkarCategory.EVENING,
      textAr = "رضيت بالله ربا، وبالإسلام دينا، وبمحمد صلى الله عليه وسلم نبيا.",
      repeat = 3,
      sourceAr = "رواه أبو داود",
    ),
    DhikrItem(
      id = "evening_7",
      category = AdhkarCategory.EVENING,
      textAr = "بسم الله الذي لا يضر مع اسمه شيء في الأرض ولا في السماء وهو السميع العليم.",
      repeat = 3,
      sourceAr = "رواه أبو داود والترمذي",
    ),
    DhikrItem(
      id = "evening_8",
      category = AdhkarCategory.EVENING,
      textAr = "أعوذ بكلمات الله التامات من شر ما خلق.",
      repeat = 3,
      sourceAr = "رواه مسلم",
    ),
    DhikrItem(
      id = "evening_9",
      category = AdhkarCategory.EVENING,
      textAr = "سبحان الله وبحمده.",
      repeat = 100,
      sourceAr = "رواه مسلم",
    ),
    DhikrItem(
      id = "evening_10",
      category = AdhkarCategory.EVENING,
      textAr = "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير.",
      repeat = 10,
      sourceAr = "رواه الترمذي",
    ),

    // أذكار بعد الصلاة
    DhikrItem(
      id = "prayer_1",
      category = AdhkarCategory.AFTER_PRAYER,
      textAr = "أستغفر الله.",
      repeat = 3,
      sourceAr = "رواه مسلم",
    ),
    DhikrItem(
      id = "prayer_2",
      category = AdhkarCategory.AFTER_PRAYER,
      textAr = "اللهم أنت السلام ومنك السلام، تباركت يا ذا الجلال والإكرام.",
      sourceAr = "رواه مسلم",
    ),
    DhikrItem(
      id = "prayer_3",
      category = AdhkarCategory.AFTER_PRAYER,
      textAr = "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير، اللهم لا مانع لما أعطيت ولا معطي لما منعت ولا ينفع ذا الجد منك الجد.",
      sourceAr = "رواه البخاري ومسلم",
    ),
    DhikrItem(
      id = "prayer_4",
      category = AdhkarCategory.AFTER_PRAYER,
      textAr = "سبحان الله.",
      repeat = 33,
      sourceAr = "رواه مسلم",
    ),
    DhikrItem(
      id = "prayer_5",
      category = AdhkarCategory.AFTER_PRAYER,
      textAr = "الحمد لله.",
      repeat = 33,
      sourceAr = "رواه مسلم",
    ),
    DhikrItem(
      id = "prayer_6",
      category = AdhkarCategory.AFTER_PRAYER,
      textAr = "الله أكبر.",
      repeat = 33,
      sourceAr = "رواه مسلم",
    ),
    DhikrItem(
      id = "prayer_7",
      category = AdhkarCategory.AFTER_PRAYER,
      textAr = "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير.",
      sourceAr = "تمام المائة بعد التسبيح — رواه مسلم",
    ),
    DhikrItem(
      id = "prayer_8",
      category = AdhkarCategory.AFTER_PRAYER,
      textAr = "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير.",
      repeat = 10,
      sourceAr = "بعد المغرب والفجر — رواه الترمذي",
    ),
    DhikrItem(
      id = "prayer_9",
      category = AdhkarCategory.AFTER_PRAYER,
      textAr = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
      sourceAr = "آية الكرسي عقب كل صلاة — رواه النسائي",
    ),

    // أذكار النوم
    DhikrItem(
      id = "sleep_1",
      category = AdhkarCategory.SLEEP,
      textAr = "باسمك اللهم أموت وأحيا.",
      sourceAr = "رواه البخاري",
    ),
    DhikrItem(
      id = "sleep_2",
      category = AdhkarCategory.SLEEP,
      textAr = "اللهم قني عذابك يوم تجمع عبادك.",
      repeat = 3,
      sourceAr = "رواه أبو داود",
    ),
    DhikrItem(
      id = "sleep_3",
      category = AdhkarCategory.SLEEP,
      textAr = "سبحان الله (33)، والحمد لله (33)، والله أكبر (34).",
      sourceAr = "تسبيح النوم — رواه البخاري ومسلم",
    ),
    DhikrItem(
      id = "sleep_4",
      category = AdhkarCategory.SLEEP,
      textAr = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
      sourceAr = "آية الكرسي عند النوم — رواه البخاري",
    ),

    // أذكار الاستيقاظ
    DhikrItem(
      id = "wake_1",
      category = AdhkarCategory.WAKE,
      textAr = "الحمد لله الذي أحيانا بعد ما أماتنا وإليه النشور.",
      sourceAr = "رواه البخاري",
    ),
    DhikrItem(
      id = "wake_2",
      category = AdhkarCategory.WAKE,
      textAr = "الحمد لله الذي عافاني في جسدي، ورد علي روحي، وأذن لي بذكره.",
      sourceAr = "رواه أبو داود",
    ),

    // أدعية من القرآن والسنة
    DhikrItem(
      id = "dua_1",
      category = AdhkarCategory.DUAS,
      textAr = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ.",
      sourceAr = "سورة البقرة: 201",
    ),
    DhikrItem(
      id = "dua_2",
      category = AdhkarCategory.DUAS,
      textAr = "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً ۚ إِنَّكَ أَنتَ الْوَهَّابُ.",
      sourceAr = "سورة آل عمران: 8",
    ),
    DhikrItem(
      id = "dua_3",
      category = AdhkarCategory.DUAS,
      textAr = "رَبِّ اشْرَحْ لِي صَدْرِي وَيَسِّرْ لِي أَمْرِي وَاحْلُلْ عُقْدَةً مِّن لِّسَانِي يَفْقَهُوا قَوْلِي.",
      sourceAr = "سورة طه: 25-28",
    ),
    DhikrItem(
      id = "dua_4",
      category = AdhkarCategory.DUAS,
      textAr = "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ.",
      sourceAr = "سورة آل عمران: 173",
    ),
    DhikrItem(
      id = "dua_5",
      category = AdhkarCategory.DUAS,
      textAr = "اللهم إني أسألك الهدى والتقى والعفاف والغنى.",
      sourceAr = "رواه مسلم",
    ),
    DhikrItem(
      id = "dua_6",
      category = AdhkarCategory.DUAS,
      textAr = "اللهم أعني على ذكرك وشكرك وحسن عبادتك.",
      sourceAr = "رواه أبو داود",
    ),
    DhikrItem(
      id = "dua_7",
      category = AdhkarCategory.DUAS,
      textAr = "اللهم إني أعوذ بك من الهم والحزن، والعجز والكسل، والبخل والجبن، وضلع الدين وغلبة الرجال.",
      sourceAr = "رواه البخاري",
    ),

    // أحكام الصلاة (نص مختصر)
    DhikrItem(
      id = "ruling_1",
      category = AdhkarCategory.RULINGS,
      titleAr = "شروط الصلاة",
      textAr = "الطهارة من الحدث والنجس، ستر العورة، استقبال القبلة، دخول الوقت، الإسلام والعقل والتمييز.",
    ),
    DhikrItem(
      id = "ruling_2",
      category = AdhkarCategory.RULINGS,
      titleAr = "أركان الصلاة",
      textAr = "النية، تكبيرة الإحرام، القيام لها، قراءة الفاتحة، الركوع، الرفع منه، السجود، الجلوس بين السجدتين، الطمأنينة، التشهد الأخير، الصلاة على النبي صلى الله عليه وسلم، السلام، مع الترتيب.",
    ),
    DhikrItem(
      id = "ruling_3",
      category = AdhkarCategory.RULINGS,
      titleAr = "واجبات الصلاة",
      textAr = "التكبيرات غير تكبيرة الإحرام، قول «سمع الله لمن حمده» للإمام والمنفرد، التسبيح في الركوع والسجود، الدعاء بين السجدتين، والتشهد الأول والجلوس له.",
    ),
    DhikrItem(
      id = "ruling_4",
      category = AdhkarCategory.RULINGS,
      titleAr = "مبطلات الصلاة",
      textAr = "الأكل والشرب عمدا، الكلام عمدا لغير مصلحة، ترك ركن أو شرط بلا عذر، انتقاض الطهارة، واستقبال القبلة بغير عذر.",
    ),
  )

  fun byCategory(category: AdhkarCategory): List<DhikrItem> =
    all.filter { it.category == category }

  fun byId(id: String): DhikrItem? = all.firstOrNull { it.id == id }
}
