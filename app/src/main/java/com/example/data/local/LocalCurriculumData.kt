package com.example.data.local

import com.example.data.api.AILessonResponse
import com.example.data.api.AILessonSection
import com.example.data.api.AIQuizQuestion
import com.example.data.api.AIQuizResponse

object LocalCurriculumData {

    val popularTopics = mapOf(
        "الفيزياء" to listOf(
            "قوانين نيوتن الثلاثة للحركة",
            "قانون أوم وتوصيل المقاومات",
            "الانكسار وقانون سنيل للضوء",
            "المكثفات والسعة الكهربية"
        ),
        "الكيمياء" to listOf(
            "الروابط الكيميائية وأنواعها",
            "الجدول الدوري الحديث وتدرج الخواص",
            "سرعة التفاعلات الكيميائية والاتزان",
            "الأحماض والقواعد ومقياس الرقم الهيدروجيني PHP"
        ),
        "اللغة العربية" to listOf(
            "كان وأخواتها وأثرها في الجملة الاسمية",
            "أنواع الخبر وأحكام المبتدأ والخبر",
            "مدرسة الإحياء والبعث في الشعر العربي",
            "صيغ المبالغة وأوزانها وإعمالها"
        ),
        "اللغة الإنجليزية" to listOf(
            "Present Perfect tense vs Past Simple",
            "Active and Passive Voice Rules",
            "If Conditional Sentences (Types 0, 1, 2, 3)",
            "Relative Clauses and Pronouns"
        ),
        "التاريخ" to listOf(
            "الحملة الفرنسية على مصر والشام",
            "محمد علي باشا وبناء مصر الحديثة",
            "ثورة 1919 والزعيم سعد زغلول",
            "الحرب العالمية الأولى وتفكك الدولة العثمانية"
        )
    )

    fun getLocalLesson(subject: String, topic: String): AILessonResponse? {
        val normalizedTopic = topic.lowercase()
        return when {
            normalizedTopic.contains("نيوتن") || normalizedTopic.contains("newton") -> {
                AILessonResponse(
                    title = "قوانين نيوتن الثلاثة للحركة وتطبيقاتها",
                    introduction = "تعتبر قوانين نيوتن الثلاثة للحركة حجر الأساس للفيزياء الكلاسيكية. فهي تربط بشكل دقيق بين حركة الأجسام في الكون والقوى المؤثرة عليها، وتساعدنا على تفسير كيف ولماذا تتحرك الكواكب، والسيارات، وكل شيء من حولنا.",
                    sections = listOf(
                        AILessonSection(
                            heading = "الأول ميكانيكا: قانون القصور الذاتي (Inertia)",
                            body = "ينص القانون الأول على أن 'الجسم الساكن يبقى ساكناً، والجسم المتحرك في خط مستقيم بسرعة ثابتة يبقى كذلك، ما لم تؤثر عليه قوة خارجية تغير من حالته'. القصور الذاتي هو ممانعة الجسم لتغيير حالته الحركية. مثال: عندما تتوقف الحافلة فجأة، يندفع الركاب للأمام لأن أجسادهم تحاول الاحتفاظ بحالة الحركة."
                        ),
                        AILessonSection(
                            heading = "الثاني ميكانيكا: قانون التسارع والقوة (Acceleration)",
                            body = "ينص القانون الثاني لنيوتن على أن 'القوة المحصلة المؤثرة على جسم تسبب تسارعاً يتناسب طردياً مع القوة وعكسياً مع كتلة الجسم'. رياضياً: القوة (F) = :الكتلة (m) مضروبة في التسارع (a). وحدة قياس القوة هي النيوتن. هذا يعني أنه لتحريك صندوق ثقيل بنفس تسارع صندوق خفيف، فإنك تحتاج لقوة أكبر بكثير!"
                        ),
                        AILessonSection(
                            heading = "الثالث ميكانيكا: الفعل ورد الفعل (Action & Reaction)",
                            body = "ينص القانون الثالث على أن 'لكل فعل رد فعل، مساوٍ له في المقدار ومضاد له في الاتجاه'. هذا القانون يفسر كيفية الطيران أو السباحة. فعندما يدفع السباح الماء بيده للخلف (فعل)، فإن الماء يدفعه للأمام بقوة مساوية (رد فعل). وكذلك محركات الصواريخ تنفث الغازات لأسفل لتندفع لأعلى."
                        )
                    ),
                    summary = "شرح ملخص القوانين:\n1. قانون القصور الذاتي: الأجسام عاجزة عن تغيير حالتها ذاتياً.\n2. قانون التسارع: العلاقة طردية بين القوة والتسارع، وعكسية مع الكتلة (F = m.a).\n3. قانون الفعل ورد الفعل: القوى دائماً توجد في الكون على شكل أزواج متساوية ومتعاكسة.",
                    studyTips = listOf(
                        "تذكر دائماً أن القوة المحصلة يجب أن تكون غير صفرية للحصول على تسارع.",
                        "الكتلة هي مقياس كمي للقصور الذاتي للجسم؛ فكلما زادت الكتلة، زاد القصور وصعب تغيير الحالة الميكانيكية."
                    )
                )
            }
            normalizedTopic.contains("كان") || normalizedTopic.contains("أخوات") -> {
                AILessonResponse(
                    title = "كان وأخواتها وأثرها في الجملة الاسمية",
                    introduction = "كان وأخواتها هي مجموعة من الأفعال الناسخة الناقصة التي تدخل على الجملة الاسمية (المبتدأ والخبر). سميت 'ناسخة' لأنها تغير حكم الخبر من الرفع للنصب، وسميت 'ناقصة' لأنها لا تكتفي بضم مرفوعها وإنما تحتاج لخبر يتمم الفائدة لمعناها.",
                    sections = listOf(
                        AILessonSection(
                            heading = "الأخوات وعملها في الجملة",
                            body = "تدخل كان أو إحدى أخواتها على الجملة الاسمية، فتبقي المبتدأ مرفوعاً ويُسمى 'اسم كان'، وتنصب الخبر ويُسمى 'خبر كان'. مثال: 'الطالبُ مجتهدٌ' جملة اسمية عادية. عند دخول كان تصبح: 'كان الطالبُ مجتهداً'. تلاحظ تغيير علامة إعراب الخبر 'مجتهداً' إلى النصب بالفتحة."
                        ),
                        AILessonSection(
                            heading = "قائمة أخوات كان الشهيرة ودلالاتها",
                            body = "1. كان: تفيد التوقيت بالماضي.\n2. أصبح: التوقيت بالصباح.\n3. أضحى: التوقيت بالضحى.\n4. ظل: التوقيت بالاستمرار طوال النهار.\n5. أمسى: التوقيت بالمساء.\n6. بات: التوقيت بالليل.\n7. صار: تفيد التحول من حال لحال (مثال: صار الماء ثلجاً).\n8. ليس: تفيد النفي والجمود (ليس لها مضارع أو أمر).\n9. ما زال، ما برح، ما انفك، ما فتئ: تفيد الاستمرار ومسبوقة بنفي."
                        ),
                        AILessonSection(
                            heading = "أنواع اسم وخبر كان وأخواتها",
                            body = "يأتي اسم كان: اسماً ظاهراً (كان الجو معتدلاً)، أو ضميراً متصلاً (كنتُ سعيداً)، أو ضميراً مستتراً (كن جميلاً). بينما يأتي خبر كان: مفرداً (منصوباً بالفتحة)، أو جملة اسمية أو فعلية في محل نصب (ظل المعلم يشرحُ)، أو شبه جملة جار ومجرور أو ظرف (بات العصفور في القفص)."
                        )
                    ),
                    summary = "ملخص القاعدة النحوية:\n- كان وأخواتها: أفعال ترفع الاسم وتنصب الخبر.\n- الخبر قد يتنوع بين مفرد، وجملة، وشبه جملة.\n- ليس فعل جامد لا يتصرف مطلقاً.",
                    studyTips = listOf(
                        "انتبه لعلامات الإعراب الفرعية: جمع المذكر ينصب بالياء (أصبح المعلمون مخلصين)، والأسماء الخمسة تنصب بالألف (صار أخوك ذا علم).",
                        "أفعال الاستمرار مثل 'زال' لا بد أن تسبق بنفي (ما أو لا) لتعمل نواسخ للجملة الاسمية."
                    )
                )
            }
            normalizedTopic.contains("perfect") || normalizedTopic.contains("past") || normalizedTopic.contains("present") -> {
                AILessonResponse(
                    title = "Present Perfect Tense vs Past Simple",
                    introduction = "Many students confuse the Present Perfect (I have done) with the Past Simple (I did). The fundamental difference is 'Time Relevance': Past Simple refers to finished actions in a finished time, while Present Perfect connects a past event to the present moment.",
                    sections = listOf(
                        AILessonSection(
                            heading = "1. The Past Simple Tense (Finished Past)",
                            body = "We use the Past Simple to talk about completed actions at a specific, finished time in the past. It often uses specific time markers like: yesterday, last week, in 2012, 5 days ago. Example: 'I visited Rome last year.' (The time 'last year' is finished, and the action is fully completed in that time frame)."
                        ),
                        AILessonSection(
                            heading = "2. The Present Perfect Tense (Connected to Present)",
                            body = "The Present Perfect (Subject + has/have + Past Participle) focuses on the result of a past action in the present, or actions with unfinished times. Common markers: already, just, yet, ever, never, since, for. Example: 'I have lost my keys.' (This means I lost them in the past, and I STILL don't have them right now—the result matters today!)."
                        )
                    ),
                    summary = "Key Comparison:\n- Past Simple: Complete action in a finished specific past period.\n- Present Perfect: Action happened in an unspecified past with a link or result in the present.",
                    studyTips = listOf(
                        "Never use specific time markers like 'yesterday' with 'have/has'. Say 'I came yesterday' NOT 'I have come yesterday'.",
                        "Use 'since' for a starting point (since April) and 'for' for a duration (for 2 hours)."
                    )
                )
            }
            else -> {
                // Return a beautiful dynamic template for other inputs so the student is never blocked!
                AILessonResponse(
                    title = "شرح موضوع: $topic",
                    introduction = "أهلاً بك في أكاديمية أستاذ أونلاين. هذا شرح محلي مكثف لموضوع '$topic' في مادة '$subject' لمساعدتك على التفوق والمذاكرة السريعة.",
                    sections = listOf(
                        AILessonSection(
                            heading = "المفاهيم الأساسية للموضوع",
                            body = "يتناول موضوع '$topic' مجموعة من المفاهيم الهامة والأساسية التي تبني وتوضح أركانه العلمية. ننصحك دائماً بفهم المبادئ الأولى وتدوين الملاحظات بخط يدك لترسيخ المعلومة وتخزينها بكفاءة في الذاكرة طويلة المدى للرجوع إليها وقت المراجعة والامتحانات."
                        ),
                        AILessonSection(
                            heading = "تطبيق عملي ودراسة تكميلية",
                            body = "لفهم '$topic' بشكل أعمق، ننصح بالربط بين المادة النظرية والتطبيقات الواقعية والمسائل والتمارين التفاعلية. المذاكرة الفعالة لا تعتمد على القراءة السلبية للكتيبات، بل على الحل والتدريب الدائم وطرح الأسئلة والتفسير الذاتي."
                        )
                    ),
                    summary = "خلاصة الدرس:\n- تم استعراض أساسيات ومبادئ موضوع $topic.\n- تدوين وحل الاختبارات هو أنسب السبل لك للاستيعاب الكامل والحفظ العملي للمنهج.",
                    studyTips = listOf(
                        "دون ملخصك الشخصي للموضوع في تبويب 'مفكرتي' لحفظ مجهودك الأكاديمي والرجوع إليه بسهولة.",
                        "قم بتجربة حل الاختبار التفاعلي لهذا الموضوع لقياس مدى فهمك للدرس الحالي."
                    )
                )
            }
        }
    }

    fun getLocalQuiz(subject: String, topic: String): AIQuizResponse {
        val normalizedTopic = topic.lowercase()
        return when {
            normalizedTopic.contains("نيوتن") || normalizedTopic.contains("newton") -> {
                AIQuizResponse(
                    questions = listOf(
                        AIQuizQuestion(
                            questionText = "ما هو القانون الفيزيائي الذي يفسر بقاء الكرة ساكنة على الأرض حتى يقوم اللاعب بركلها؟",
                            options = listOf("قانون نيوتن الأول", "قانون نيوتن الثاني", "قانون نيوتن الثالث", "قانون الجذب الكوني"),
                            correctIndex = 0,
                            explanation = "قانون نيوتن الأول (القصور الذاتي) ينص على أن الجسم الساكن يحافظ على حالة سكونه ما لم تؤثر عليه قوة خارجية (كركلة اللاعب)."
                        ),
                        AIQuizQuestion(
                            questionText = "إذا أثرت قوة ثابتة على جسم ذي كتلة متناقصة تدريجياً، فماذا يحدث لعجلة (تسارع) الجسم؟",
                            options = listOf("تتناقص تدريجياً", "تتزايد تدريجياً", "تظلا ثابتة تماماً", "تتذبذب عشوائياً"),
                            correctIndex = 1,
                            explanation = "حسب قانون نيوتن الثاني: التسارع يساوي القوة مقسومة على الكتلة (a = F/m). لذا، عند ثبات القوة ونقصان الكتلة، يزداد التسارع (علاقة عكسية)."
                        ),
                        AIQuizQuestion(
                            questionText = "يندفع طائر للأمام في الهواء نتيجة لدفع جناحيه للهواء للخلف. أي من قوانين نيوتن يفسر هذه الظاهرة؟",
                            options = listOf("قانون نيوتن الثاني", "قانون الجاذبية", "قانون نيوتن الأول", "قانون نيوتن الثالث"),
                            correctIndex = 3,
                            explanation = "قانون نيوتن الثالث (لكل فعل رد فعل مساوٍ له ومضاد له بالاتجاه). الطائر يدفع الهواء للخلف (فعل) فيدفعه الهواء للأمام (رد فعل)."
                        ),
                        AIQuizQuestion(
                            questionText = "أي من الكميات التالية تعتبر مقياساً للقصور الذاتي للجسم؟",
                            options = listOf("وزن الجسم", "سرعة الجسم", "كتلة الجسم", "طاقة حركة الجسم"),
                            correctIndex = 2,
                            explanation = "كتلة الجسم هي المقياس الكمي للقصور الذاتي؛ فكلما كبرت كتلة الجسم كلما كان من الصعب تغيير حالته الحركية."
                        )
                    )
                )
            }
            normalizedTopic.contains("كان") || normalizedTopic.contains("أخوات") -> {
                AIQuizResponse(
                    questions = listOf(
                        AIQuizQuestion(
                            questionText = "حدّد اسم الفعل الناسخ في جملة: 'كنتُ من المتفوقين في امتحانات المواد الدراسية'.",
                            options = listOf("ضمير مستتر تقديره أنا", "متصل هو تاء الفاعل (تُ)", "المتفوقين", "شبه الجملة (من المتفوقين)"),
                            correctIndex = 1,
                            explanation = "التاء المتصلة بـ 'كنتُ' هي تاء الفاعل مبنية في محل رفع اسم كان."
                        ),
                        AIQuizQuestion(
                            questionText = "ما إعراب كلمة 'ذا' في جملة: 'صار الطالبُ ذا علمٍ وأدبٍ رفيع'؟",
                            options = listOf("اسم صار مرفوع بالضمة", "مضاف إليه مجرور بالكسرة", "خبر صار منصوب وعلامة نصبه الألف", "نعت منصوب بالفتحة المقدرة"),
                            correctIndex = 2,
                            explanation = "كلمة 'ذا' هي خبر صار منصوب بالنيابة لأنها من الأسماء الخمسة، وعلامة نصب الأسماء الخمسة هي الألف."
                        ),
                        AIQuizQuestion(
                            questionText = "أي الأفعال التالية يعتبر فعلاً ناسخاً جامداً لا يتصرف مطلقاً بالماضي أو المضارع؟",
                            options = listOf("صار", "ليس", "ما زال", "ظل"),
                            correctIndex = 1,
                            explanation = "فعل 'ليس' هو فعل جامد مخصص للنفي ولا يتصرف فلا يأتي منه تصريف مضارع أو أمر مطلقاً."
                        ),
                        AIQuizQuestion(
                            questionText = "ما هو نوع خبر الفعل الناسخ في الجملة التالية: 'ظل المعلمُ يزرعُ القِيَم والمبادئ في تلاميذه'؟",
                            options = listOf("خبر مفرد", "خبر جملة فعلية", "خبر جملة اسمية", "خبر شبه جملة ظرفي"),
                            correctIndex = 1,
                            explanation = "الخبر هنا هو جملة 'يزرع' المكونة من الفعل والفاعل المستتر في محل نصب خبر ظل، وهو بالتالي خبر جملة فعلية."
                        )
                    )
                )
            }
            normalizedTopic.contains("perfect") || normalizedTopic.contains("past") || normalizedTopic.contains("present") -> {
                AIQuizResponse(
                    questions = listOf(
                        AIQuizQuestion(
                            questionText = "Complete the sentence: 'She _______ in Germany since 2018.'",
                            options = listOf("lives", "has lived", "had lived", "lived"),
                            correctIndex = 1,
                            explanation = "We use the Present Perfect ('has lived') here because 'since 2018' connects a golden past starting point to her present continuation of living there."
                        ),
                        AIQuizQuestion(
                            questionText = "Choose the correct past sentence with a finished time marker:",
                            options = listOf(
                                "I have gone to London yesterday.",
                                "I went to London yesterday.",
                                "I have went to London yesterday.",
                                "I was go to London yesterday."
                            ),
                            correctIndex = 1,
                            explanation = "Because 'yesterday' is a finished time, we must use the Past Simple 'went'. We cannot use Present Perfect with specific finished past times."
                        ),
                        AIQuizQuestion(
                            questionText = "What is the present effect in: 'I am so happy because I have passed my English exam!'?",
                            options = listOf(
                                "Passing the exam is a future dream.",
                                "The exam is happening now.",
                                "I am happy right now as a direct result of passing the exam.",
                                "I failed the exam last week."
                            ),
                            correctIndex = 2,
                            explanation = "Present Perfect connects past actions (passing) to present results (being happy!). This describes a past action with an immediate present impact."
                        )
                    )
                )
            }
            else -> {
                // General Quiz dynamic options
                AIQuizResponse(
                    questions = listOf(
                        AIQuizQuestion(
                            questionText = "سؤال 1: قياس الفهم والاستيعاب لموضوع: $topic. ما هي الطريقة المثلى لتثبيت معلومات الدروس؟",
                            options = listOf("الحفظ الصم دون فهم", "التدريب وحل الأسئلة واستنباط الخلاصة", "تجاهل الواجبات المدرسية", "النوم وعدم القراءة الكافية"),
                            correctIndex = 1,
                            explanation = "الدراسات الأكاديمية تؤكد أن حل التمارين التفاعلية والشرح للغير يضاعف استيعاب المفاهيم للمدى الطويل."
                        ),
                        AIQuizQuestion(
                            questionText = "سؤال 2: ما هي خطوتك التالية المقترحة بعد نهاية قراءة ملخص درس علمي؟",
                            options = listOf("إجراء اختبار تفاعلي سريع ومراجعة الملاحظات", "الانتظار لليوم التالي لنسيان الدرس", "عدم كتابة أي ملاحظات", "البدء بموضوع آخر دون حل تمارين"),
                            correctIndex = 0,
                            explanation = "الاختبار التفاعلي الفوري بعد المذاكرة يساعد على ترسيخ النقاط وسد الفجوات في الفهم."
                        ),
                        AIQuizQuestion(
                            questionText = "سؤال 3: أين يتم حفظ الملاحظات وتلخيصات الدروس الهامة في تدوينك الشخصي؟",
                            options = listOf("على أوراق عشوائية تضيع بسهولة", "في دفتر 'مفكرتي ومكتبتي' بالتطبيق لحفظها رقمياً ومراجعتها", "لا داعي لحفظ أي ملاحظات", "حفظها بالذاكرة دون كتابة"),
                            correctIndex = 1,
                            explanation = "تخزين الملاحظات الأكاديمية رقمياً يضمن بقاء مجهودك آمناً وقابلاً للوصول في أي لحظة."
                        )
                    )
                )
            }
        }
    }
}
