package com.alnoor.bookapp.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.domain.model.BookSummary
import com.alnoor.bookapp.domain.model.LibraryMeta
import com.alnoor.bookapp.ui.components.BookIcons
import com.alnoor.bookapp.ui.components.MinimalSectionBreak
import com.alnoor.bookapp.ui.components.QafBookCoverThumbnail
import com.alnoor.bookapp.ui.components.QafCircleButton
import com.alnoor.bookapp.ui.components.qafBounceClick
import com.alnoor.bookapp.ui.theme.EditorialNaskhFontFamily
import com.alnoor.bookapp.ui.theme.LiteraryArabicFontFamily
import com.alnoor.bookapp.ui.theme.LocalAdaptiveLayout
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import com.alnoor.bookapp.ui.theme.UiArabicFontFamily

private data class BioSection(
    val numeral: String,
    val title: String,
    val paragraphs: List<String>,
)

private data class BioMilestone(
    val year: String,
    val label: String,
)

private val ESSENTIAL_SLUGS = listOf(
    "al_noor_al_khalid",
    "emerald_hills_1",
    "al_jarra_al_mashrukha",
    "shadd_al_rihal",
    "adwa_quraniyya",
    "al_mawshur_1",
)

private val ENGLISH_SECTIONS = listOf(
    BioSection(
        numeral = "I",
        title = "A Childhood on the Erzurum Plateau",
        paragraphs = listOf(
            "Muhammed Fethullah Gülen was born on April 27, 1941, in Korucuk, a quiet farming village on the high plains of Pasinler near Erzurum in eastern Anatolia. Winters there arrived early and lingered long, and the rhythms of daily life revolved around the fields, the village mosque, and evenings spent indoors beside a kerosene lamp.",
            "His earliest classroom was his own home. His mother, Refia, taught him to read the Qur'an before dawn during years when formal religious instruction was scarce, while his father, Ramiz Efendi — a village imam steeped in Arabic and Persian — spoke of the Prophet's Companions as though they were beloved elders who had just left the room. When the family settled in the neighboring village of Alvar in 1949, the young boy came within the quiet spiritual orbit of Muhammed Lütfi Efendi, remembered across Anatolia as Alvarlı Efe, whose gentle poetry and devotion left a lifelong mark on his temperament.",
            "Although changing family postings cut short his state schooling, Gülen turned wholeheartedly to the classical madrasa tradition in Erzurum. At the historic Kurşunlu Mosque and under respected regional teachers such as Osman Bektaş, he mastered Arabic morphology, syntax, jurisprudence, hadith, and Qur'anic exegesis. Around the same time he encountered the Risale-i Nur of Bediüzzaman Said Nursî — writings that convinced him that religious conviction and modern scientific inquiry were not rivals, but two windows opening onto the same truth.",
        ),
    ),
    BioSection(
        numeral = "II",
        title = "From the Pulpit of Edirne to İzmir",
        paragraphs = listOf(
            "In 1959, at eighteen years of age, Gülen passed the state preacher examinations and left eastern Turkey for Edirne, where he was appointed to the fifteenth-century Üç Şerefeli Mosque. Living with deliberate austerity in a bare room beside the courtyard, he divided his days between pastoral duties and late-night reading that ranged far beyond theology — into classical Persian verse, history, psychology, and European philosophy.",
            "His public voice matured after his transfer to İzmir's Kestanepazarı Mosque in 1966. There, his Friday sermons and evening circles drew not only mosque regulars, but university students, schoolteachers, shopkeepers, and artisans. Listeners remembered a preacher who spoke with uncommon emotional intensity — often moved to tears while recounting the mercy of the Prophet — yet addressed concrete questions of education, ethics, and social responsibility.",
            "Drawing on a diagnosis shared by earlier reformers, he spoke often of three quiet illnesses holding societies back: ignorance, poverty, and internal division. His prescription was patient and civic rather than political — to answer ignorance with good schools, poverty with honest enterprise and charity, and division with dialogue and mutual respect. Out of those modest student dormitories, study camps, and community circles grew the civic educational endeavor later known simply as Hizmet, or Service.",
        ),
    ),
    BioSection(
        numeral = "III",
        title = "The Written Word and Spiritual Renewal",
        paragraphs = listOf(
            "In February 1979, Gülen helped launch Sızıntı (The Spring), a monthly journal dedicated to bridging contemporary science, literature, and spiritual contemplation. Its signature opening essays — written by Gülen himself in a lyrical, reflective cadence — became a touchstone for generations of readers and marked the beginning of an extraordinarily prolific literary career.",
            "Over five decades, his sermons, essays, and study circles crystallized into more than seventy books, translated into nearly forty languages. At the heart of that library stands The Infinite Light (Al-Noor Al-Khalid), a deeply felt portrait of the Prophet Muhammad's life and moral character; Emerald Hills of the Heart, a multi-volume map of inner sincerity, humility, and spiritual stations; and candid collections such as The Cracked Pitcher and Criteria or Lights of the Way, in which timeless spiritual discipline meets the restless questions of modern life.",
            "Across every subject he touched — whether interpreting Surah Al-Fatiha, wrestling with questions of destiny, or advocating interfaith hospitality — his prose returned to a single conviction: lasting renewal begins inside the human conscience, through knowledge joined with compassion.",
        ),
    ),
    BioSection(
        numeral = "IV",
        title = "Quiet Years in Pennsylvania and Legacy",
        paragraphs = listOf(
            "Throughout the 1990s, Gülen became a visible advocate for interfaith and intercultural encounter, meeting with religious leaders, scholars, and civic figures — including Pope John Paul II in Rome in 1998 — to argue that communities of faith share a common moral duty to protect human dignity and peace. In 2008, an international reader poll conducted jointly by Foreign Policy and Prospect magazines named him first among the world's top public intellectuals.",
            "In March 1999, following recurring heart ailments, he traveled to the United States for medical care and settled in the wooded foothills of Saylorsburg, Pennsylvania. What began as a convalescence became twenty-five years of quiet seclusion — days structured around dawn prayer, reading classical texts with visiting students, editing manuscripts, and answering letters from across the globe.",
            "Even as his later years were shadowed by painful political turmoil in his homeland and years of frail health, he continued writing and teaching until the end. Muhammed Fethullah Gülen passed away on October 20, 2024, in Pennsylvania at the age of eighty-three, leaving behind a vast body of work devoted to the harmony of mind and heart.",
        ),
    ),
)

private val ARABIC_SECTIONS = listOf(
    BioSection(
        numeral = "١",
        title = "جذورٌ في هضاب أرضروم",
        paragraphs = listOf(
            "وُلد الأستاذ محمد فتح الله كولن في السابع والعشرين من أبريل عام ١٩٤١م في قرية «كوروجك» الهادئة التابعة لقضاء «باسنلر» في ولاية أرضروم شرق الأناضول؛ هناك حيث يطول الشتاء وتغمر الثلوج السهول، وتدور أيام الناس حول الأرض والمسجد ومجالس السمر الدافئة على ضوء السراج.",
            "كانت مدرسته الأولى في بيته؛ إذ تلقّى حروف القرآن الكريم على يدي والدته السيدة «رفيعة» في ساعات السَّحَر المبكرة، بينما كان والده الإمام «رامز أفندي» — المتضلع في العربية والفارسية — يروي له سير الصحابة رضوان الله عليهم بحبّ وخشوع كأنهم جلاس البيت وأهله. وحين انتقلت الأسرة إلى قرية «ألفار» عام ١٩٤٩م، تفتّح وجدان الفتى في رحاب الشيخ الشاعر محمد لطفي أفندي المعروف بـ«ألفارلي أفه»، فتشربت روحه رقة الذوق وصدق الإقبال على الله.",
            "ولمّا حال تنقّل الأسرة دون إتمام دراسته النظامية، أقبل بكليته على حلقات العلم التقليدية في أرضروم؛ فدرس في مدرسة جامع «قورشونلو» وعلى كبار علماء المنطقة كالشيخ عثمان بكتاش علومَ الصرف والنحو والفقه والحديث والتفسير. وفي تلك السنوات المبكرة التقى بـ«رسائل النور» للعلامة بديع الزمان سعيد النورسي، فترسّخت في وعيه قناعةٌ راسخة بأن الإيمان الصادق والعلم الحديث جناحان متكاملان لا يتخاصمان.",
        ),
    ),
    BioSection(
        numeral = "٢",
        title = "من منبر أدرنة إلى إزمير",
        paragraphs = listOf(
            "في عام ١٩٥٩م، ولمّا يبلغ التاسعة عشرة من عمره، اجتاز امتحان الوعظ والإمامة الرسمي وانتقل من شرق الأناضول إلى مدينة أدرنة ليتولى مهامه في جامع «أوتش شرفلي» العريق. عاش هناك حياةً يغلب عليها الزهد والبساطة في غرفة متواضعة بجوار المسجد، يوزّع يومه بين الإرشاد والقراءة المتواصلة في التراث الإسلامي والأدب الفارسي والتاريخ والفلسفات الحديثة.",
            "ثم كانت محطته الفارقة في مدينة إزمير عام ١٩٦٦م إماماً وواعظاً في جامع «كستانة بازاري»؛ حيث اتسعت دائرة مستمعيه لتشمل طلاب الجامعات والمعلمين وأرباب الحرف، وتجاوبت القلوب مع خطابه الوجداني العميق الذي يجمع بين حرارة الإيمان ورصانة الفكر، ودمعةٍ صادقة تفيض كلما ذُكرت سيرة المصطفى صلى الله عليه وسلم.",
            "شخّص الأستاذ كولن ثلاث علل كبرى تقف حجر عثرة أمام نهضة المجتمعات: الجهل والفقر والتفرّق؛ ورأى أن علاجها الحقيقي يبدأ بالتعليم وبناء الإنسان وتزكية روحه وعقله معاً، لا بالصدام أو الانكفاء. ومن تلك السكنيات الطلابية البسيطة وحلقات القراءة الصيفية تبلور مشروعه التربوي والمدني الذي عُرف لاحقاً بـ«الخدمة».",
        ),
    ),
    BioSection(
        numeral = "٣",
        title = "الكلمة المكتوبة وإرث التجديد",
        paragraphs = listOf(
            "في فبراير عام ١٩٧٩م أشرقت مجلة «سيزينتي» (الينبوع) الشهرية لتفتح نافذةً تجمع بين معطيات العلم المعاصر والتأمل الإيماني والذائقة الأدبية، وكان الأستاذ يكتب افتتاحياتها بأسلوبه الشعري المرهف، فصارت تلك الصفحات نواةً لرحلة تأليفٍ خصبة امتدت لأكثر من خمسة عقود.",
            "أثمرت هذه المسيرة أكثر من سبعين كتاباً تُرجمت إلى قرابة أربعين لغةً حول العالم، وتضم هذه المكتبة ثمانيةً وعشرين مؤلَّفاً منها مترجمةً إلى العربية؛ تتصدرها السيرة النبوية الروحية «النور الخالد»، وموسوعة السلوك والرقائق «تلال القلب الزمردية»، إلى جانب «الجرة المشروخة» و«الموازين أو أضواء على الطريق» و«أضواء قرآنية في سماء الوجدان».",
            "وفي كل ما خطّه — سواء في تدبّر الفاتحة أو مناقشة إشكالات العصر أو الدعوة إلى التسامح والحوار — ظلّ خيطٌ واحد يجمع شتات فكره: أن إصلاح العالم يبدأ من إصلاح الضمير، وأن العقل المستنير والقلب الرحيم هما عماد كل حضارة إنسانية.",
        ),
    ),
    BioSection(
        numeral = "٤",
        title = "سنوات الخلوة والرحيل",
        paragraphs = listOf(
            "برز الأستاذ كولن خلال تسعينيات القرن العشرين صوتاً داعياً إلى الحوار البنّاء والتعايش السلمي بين أتباع الأديان والثقافات، فالتقى بعدد من القيادات الدينية والفكرية العالمية — ومنها لقاؤه بالبابا يوحنا بولس الثاني في روما عام ١٩٩٨م — مؤكداً أن المشتركات الإنسانية أوسع من الخلافات. وفي عام ٢٠٠٨م اختير في المرتبة الأولى ضمن استطلاع عالمي مشترك لمجلتي «فورين بوليسي» و«بروسبيكت» لأبرز المفكرين في العالم.",
            "وفي مارس عام ١٩٩٩م سافر إلى الولايات المتحدة طلباً للعلاج إثر عوارض صحية في القلب، واستقرّ به المقام في تلال «سيلورسبورغ» الهادئة بولاية بنسلفانيا؛ حيث قضى خمساً وعشرين سنةً في خلوةٍ علمية وروحية عامرة بالصلاة وإقراء المتون للطلبة ومراجعة المؤلفات والكتابة.",
            "ورغم ما شاب سنواته الأخيرة من ابتلاءات سياسية قاسية وضعفٍ في الجسد، بقي وفيّاً للقلم والذكر والدرس حتى لقي ربّه في العشرين من أكتوبر عام ٢٠٢٤م عن عمر ناهز الثالثة والثمانين، تاركاً إرثاً فكرياً وأدبياً مفتوحاً أمام القراء والباحثين.",
        ),
    ),
)

private val ENGLISH_MILESTONES = listOf(
    BioMilestone("1941", "Born April 27 in Korucuk, Erzurum; learned Qur'an and classical Arabic in his childhood home."),
    BioMilestone("1959", "Licensed as a state preacher and appointed to the historic Üç Şerefeli Mosque in Edirne."),
    BioMilestone("1966", "Transferred to Kestanepazarı Mosque in İzmir, sparking student circles and civic education initiatives."),
    BioMilestone("1979", "Helped establish Sızıntı journal, inaugurating five decades of literary and theological authorship."),
    BioMilestone("1998", "Met Pope John Paul II in Rome as part of broader interfaith and intercultural dialogue efforts."),
    BioMilestone("1999", "Relocated to Saylorsburg, Pennsylvania for health care, dedicating his days to study and writing."),
    BioMilestone("2008", "Ranked first in the Foreign Policy & Prospect global poll of leading public intellectuals."),
    BioMilestone("2024", "Passed away on October 20 in Pennsylvania at age 83, leaving more than 70 published works."),
)

private val ARABIC_MILESTONES = listOf(
    BioMilestone("١٩٤١", "وُلد في ٢٧ أبريل بقرية كوروجك في أرضروم، ونشأ في بيت علمٍ وقرآن."),
    BioMilestone("١٩٥٩", "اجتاز امتحان الوعظ الرسمي وتولى مهامه في جامع أوتش شرفلي التاريخي بأدرنة."),
    BioMilestone("١٩٦٦", "انتقل إلى جامع كستانة بازاري في إزمير، حيث انطلقت حلقات الطلبة والمبادرات التعليمية."),
    BioMilestone("١٩٧٩", "أطلق مجلة «سيزينتي» (الينبوع) وكتب افتتاحياتها فاتحاً مسيرة تأليف امتدت لعقود."),
    BioMilestone("١٩٩٨", "التقى البابا يوحنا بولس الثاني في روما ضمن مبادرات الحوار والتعايش بين الأديان."),
    BioMilestone("١٩٩٩", "استقر في سيلورسبورغ بولاية بنسلفانيا طلباً للعلاج، متفرغاً للكتابة وتدريس المتون."),
    BioMilestone("٢٠٠٨", "جاء في المرتبة الأولى باستطلاع مجلتي «فورين بوليسي» و«بروسبيكت» لأبرز مفكري العالم."),
    BioMilestone("٢٠٢٤", "توفي في ٢٠ أكتوبر بالولايات المتحدة عن ٨٣ عاماً، تاركاً أزيد من سبعين مؤلَّفاً."),
)

/**
 * Editorial Monochrome Author Biography Screen:
 * Crafted to read like a dignified literary monograph matching the Swiss-editorial gallery aesthetic.
 */
@Composable
fun AuthorBiographyScreen(
    libraryMeta: LibraryMeta,
    books: List<BookSummary>,
    onBack: () -> Unit,
    onSelectBook: (bookId: Int) -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val haptic = LocalHapticFeedback.current

    val sections = if (strings.isEnglish) ENGLISH_SECTIONS else ARABIC_SECTIONS
    val milestones = if (strings.isEnglish) ENGLISH_MILESTONES else ARABIC_MILESTONES

    val essentialBooks = remember(books) {
        val bySlug = books.associateBy { it.slug }
        ESSENTIAL_SLUGS.mapNotNull { slug -> bySlug[slug]?.takeIf { it.isAvailable } }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter,
    ) {
    Column(
        modifier = Modifier
            .widthIn(max = adaptive.maxReaderProseWidth)
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // 1. Minimal Symmetrical Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            QafCircleButton(
                icon = BookIcons.BackArrow,
                contentDescription = "Back",
                size = 36.dp,
                iconSize = 17.dp,
                onClick = onBack,
            )

            Text(
                text = strings.aboutAuthor,
                fontFamily = uiFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.5.sp,
                color = palette.inkPrimary,
            )

            Spacer(Modifier.size(36.dp))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 44.dp),
        ) {
            // 2. Architectural Literary Frontispiece Header
            item(key = "bio_frontispiece") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(top = 12.dp, bottom = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Geometric 8-pointed copperplate medallion emblem
                    Box(
                        modifier = Modifier.size(72.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val ringColor = palette.cardBorder
                        val inkColor = palette.inkPrimary
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val rOuter = size.minDimension * 0.48f
                            val rInner = size.minDimension * 0.39f
                            drawCircle(
                                color = ringColor,
                                radius = rOuter,
                                center = center,
                                style = Stroke(width = 1.dp.toPx()),
                            )
                            drawCircle(
                                color = inkColor.copy(alpha = 0.25f),
                                radius = rInner,
                                center = center,
                                style = Stroke(width = 0.75.dp.toPx()),
                            )
                            // Four cardinal architectural ticks
                            val tick = 4.dp.toPx()
                            drawLine(inkColor, Offset(center.x, center.y - rOuter), Offset(center.x, center.y - rOuter + tick), 1.2.dp.toPx())
                            drawLine(inkColor, Offset(center.x, center.y + rOuter - tick), Offset(center.x, center.y + rOuter), 1.2.dp.toPx())
                            drawLine(inkColor, Offset(center.x - rOuter, center.y), Offset(center.x - rOuter + tick, center.y), 1.2.dp.toPx())
                            drawLine(inkColor, Offset(center.x + rOuter - tick, center.y), Offset(center.x + rOuter, center.y), 1.2.dp.toPx())
                        }
                        Icon(
                            imageVector = BookIcons.FeatherQuill,
                            contentDescription = null,
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(26.dp),
                        )
                    }

                    Text(
                        text = if (strings.isEnglish) "BIOGRAPHY  ·  1941 – 2024" else "سيرة المؤلف  ·  ١٩٤١ – ٢٠٢٤",
                        fontFamily = uiFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.5.sp,
                        letterSpacing = if (strings.isEnglish) 1.1.sp else 0.sp,
                        color = palette.inkMuted,
                    )

                    Text(
                        text = if (strings.isEnglish) "M. Fethullah Gülen" else "محمد فتح الله كولن",
                        style = TextStyle(
                            fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 27.sp,
                            letterSpacing = if (strings.isEnglish) (-0.6).sp else 0.sp,
                            color = palette.inkPrimary,
                            textAlign = TextAlign.Center,
                        ),
                    )

                    Text(
                        text = if (strings.isEnglish) "محمد فتح الله كولن" else "M. Fethullah Gülen",
                        style = TextStyle(
                            fontFamily = if (strings.isEnglish) LiteraryArabicFontFamily else uiFont,
                            fontSize = if (strings.isEnglish) 19.sp else 14.sp,
                            color = palette.inkSecondary,
                            textAlign = TextAlign.Center,
                        ),
                    )

                    Text(
                        text = if (strings.isEnglish) {
                            "Scholar, Educator & Author  ·  Erzurum — Pennsylvania"
                        } else {
                            "عالم ومربٍّ ومفكر  ·  أرضروم — بنسلفانيا"
                        },
                        fontFamily = uiFont,
                        fontSize = 12.5.sp,
                        color = palette.inkMuted,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(Modifier.height(4.dp))

                    // Quiet monochrome 3-column literary fact strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.surfaceSubtle)
                            .border(0.8.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                            .padding(vertical = 14.dp, horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BioFactCell(
                            modifier = Modifier.weight(1f),
                            value = if (strings.isEnglish) "70+" else "+٧٠",
                            label = if (strings.isEnglish) "Books" else "مؤلَّفاً",
                        )
                        Box(
                            modifier = Modifier
                                .width(0.8.dp)
                                .height(28.dp)
                                .background(palette.divider),
                        )
                        BioFactCell(
                            modifier = Modifier.weight(1f),
                            value = if (strings.isEnglish) "40+" else "+٤٠",
                            label = if (strings.isEnglish) "Languages" else "لغة عالمية",
                        )
                        Box(
                            modifier = Modifier
                                .width(0.8.dp)
                                .height(28.dp)
                                .background(palette.divider),
                        )
                        BioFactCell(
                            modifier = Modifier.weight(1f),
                            value = "${libraryMeta.availableBooks}",
                            label = if (strings.isEnglish) "In Library" else "في المكتبة",
                        )
                    }
                }
            }

            // 3. Dignified Literary Epigraph Pull-Quote
            item(key = "bio_epigraph") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 26.dp)
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(palette.inkPrimary),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (strings.isEnglish) {
                                "“True civilization is built neither by force nor by haste, but by hearts polished in humility and minds illuminated by knowledge.”"
                            } else {
                                "«لا تُبنى الحضارة الحقّة بالقوة ولا بالعجلة، بل بقلوبٍ صقلها التواضع وعقولٍ أنارها العلم والرحمة.»"
                            },
                            style = TextStyle(
                                fontFamily = if (strings.isEnglish) uiFont else LiteraryArabicFontFamily,
                                fontStyle = if (strings.isEnglish) FontStyle.Italic else FontStyle.Normal,
                                fontSize = if (strings.isEnglish) 14.5.sp else 17.5.sp,
                                lineHeight = if (strings.isEnglish) 24.sp else 32.sp,
                                color = palette.inkPrimary,
                                textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                            ),
                        )
                        Text(
                            text = if (strings.isEnglish) "Core theme across his essays on renewal" else "من جوهر فكره في الإصلاح والتجديد",
                            fontFamily = uiFont,
                            fontSize = 11.sp,
                            color = palette.inkMuted,
                        )
                    }
                }
            }

            // 4. Four Flowing Literary Essay Chapters
            items(items = sections, key = { "bio_sec_${it.numeral}" }) { section ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = section.numeral,
                            fontFamily = uiFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            color = palette.inkMuted,
                        )
                        Text(
                            text = section.title,
                            style = TextStyle(
                                fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp,
                                letterSpacing = if (strings.isEnglish) (-0.3).sp else 0.sp,
                                color = palette.inkPrimary,
                                textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                            ),
                        )
                    }

                    section.paragraphs.forEach { para ->
                        Text(
                            text = para,
                            style = TextStyle(
                                fontFamily = if (strings.isEnglish) uiFont else EditorialNaskhFontFamily,
                                fontSize = if (strings.isEnglish) 14.5.sp else 17.5.sp,
                                lineHeight = if (strings.isEnglish) 25.5.sp else 33.sp,
                                color = palette.inkSecondary,
                                textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                                textAlign = if (strings.isEnglish) TextAlign.Start else TextAlign.Justify,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // 5. Chronological Milestones Timeline (Vertical Architectural Rail)
            item(key = "bio_timeline") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    HorizontalDivider(color = palette.divider, thickness = 0.8.dp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (strings.isEnglish) "MILESTONES" else "محطات في حياته",
                        fontFamily = uiFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        letterSpacing = if (strings.isEnglish) 0.9.sp else 0.sp,
                        color = palette.inkMuted,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        milestones.forEachIndexed { idx, item ->
                            val isLast = idx == milestones.lastIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Text(
                                    text = item.year,
                                    fontFamily = uiFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = palette.inkPrimary,
                                    modifier = Modifier
                                        .width(42.dp)
                                        .padding(top = 1.dp),
                                )
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxHeight(),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 5.dp)
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(palette.inkPrimary),
                                    )
                                    if (!isLast) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .width(1.dp)
                                                .background(palette.cardBorder),
                                        )
                                    }
                                }
                                Text(
                                    text = item.label,
                                    style = TextStyle(
                                        fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                                        fontSize = 13.sp,
                                        lineHeight = 21.sp,
                                        color = palette.inkSecondary,
                                        textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(bottom = if (isLast) 4.dp else 16.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 6. Essential Works in This Library (Directly Openable Copperplate Covers)
            if (essentialBooks.isNotEmpty()) {
                item(key = "bio_essential_works") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 26.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 24.dp),
                            color = palette.divider,
                            thickness = 0.8.dp,
                        )
                        Text(
                            text = if (strings.isEnglish) "ESSENTIAL WORKS IN THIS LIBRARY" else "من أبرز مؤلفاته في هذه المكتبة",
                            fontFamily = uiFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            letterSpacing = if (strings.isEnglish) 0.9.sp else 0.sp,
                            color = palette.inkMuted,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(items = essentialBooks, key = { "bio_bk_${it.id}" }) { bk ->
                                Column(
                                    modifier = Modifier
                                        .width(96.dp)
                                        .qafBounceClick(pressedScale = 0.95f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectBook(bk.id)
                                        },
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    QafBookCoverThumbnail(
                                        book = bk,
                                        compact = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Text(
                                        text = if (strings.isEnglish) bk.titleEn else bk.titleAr,
                                        style = TextStyle(
                                            fontFamily = if (strings.isEnglish) uiFont else UiArabicFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp,
                                            color = palette.inkPrimary,
                                            textDirection = if (strings.isEnglish) TextDirection.Ltr else TextDirection.Rtl,
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. Quiet Editorial Colophon
            item(key = "bio_colophon") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MinimalSectionBreak()
                    Text(
                        text = if (strings.isEnglish) {
                            "Compiled from gulenarabic.com and published biographical records."
                        } else {
                            "أُعدّت هذه الترجمة استناداً إلى الموقع الرسمي gulenarabic.com والمصادر التوثيقية المعتمدة."
                        },
                        fontFamily = uiFont,
                        fontSize = 11.sp,
                        color = palette.inkMuted,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun BioFactCell(
    modifier: Modifier,
    value: String,
    label: String,
) {
    val palette = LocalEditorialPalette.current
    val uiFont = LocalUiFontFamily.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            fontFamily = uiFont,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = palette.inkPrimary,
        )
        Text(
            text = label,
            fontFamily = uiFont,
            fontSize = 10.5.sp,
            color = palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
