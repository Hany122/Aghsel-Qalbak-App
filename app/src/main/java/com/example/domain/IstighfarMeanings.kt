package com.example.domain

import org.json.JSONArray
import java.math.BigInteger

/**
 * Single educational Istighfar meaning entry supplied by the user in numbered batches.
 */
data class IstighfarMeaning(
    val id: String,
    val number: Int,
    val batchId: String,
    val batchNumber: Int,
    val title: String,
    val text: String,
    val reference: String? = null
)

/**
 * Logical batch container allowing future batches (e.g., ISTIGHFAR_BATCH_02)
 * to be plugged into [IstighfarMeaningsLibrary] without changing display logic.
 */
data class IstighfarMeaningBatch(
    val batchId: String,
    val batchNumber: Int,
    val meanings: List<IstighfarMeaning>
)

/**
 * Batch 01 (Meanings 001 to 030) — added verbatim from user request.
 */
object IstighfarBatch01 {
    const val BATCH_ID = "ISTIGHFAR_BATCH_01"
    const val BATCH_NUMBER = 1

    val batch = IstighfarMeaningBatch(
        batchId = BATCH_ID,
        batchNumber = BATCH_NUMBER,
        meanings = listOf(
            IstighfarMeaning(
                id = "${BATCH_ID}_001",
                number = 1,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "ما معنى الاستغفار؟",
                text = "الاستغفار هو أن تسأل الله أن يغفر ذنبك، ويستر تقصيرك، ويتجاوز عن خطئك. فهو سؤال العبد ربَّه المغفرة والرحمة.",
                reference = "سورة النساء، الآية 110."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_002",
                number = 2,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "الله وحده يغفر الذنوب",
                text = "حين تستغفر، فأنت تتوجه إلى الله؛ فهو الذي يملك مغفرة الذنوب، فلا تطلب المغفرة إلا منه.",
                reference = "سورة آل عمران، الآية 135."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_003",
                number = 3,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "الاستغفار اعتراف بالتقصير",
                text = "من معاني الاستغفار أن يعترف الإنسان بأنه قد قصّر وأخطأ، وألا يغتر بنفسه أو يرى أنه لا يحتاج إلى عفو الله.",
                reference = "مستفاد من سورة آل عمران، الآية 135."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_004",
                number = 4,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "تذكّر الله بعد الذنب",
                text = "المؤمن إذا أخطأ لا يسترسل في الغفلة، بل يتذكر ربه ويرجع إليه ويستغفره.",
                reference = "سورة آل عمران، الآية 135."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_005",
                number = 5,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "لا تصرّ على الخطأ",
                text = "الاستغفار الصادق ليس كلمات تُقال مع الإصرار على المعصية، بل يصاحبه ترك الإصرار على الذنب والسعي إلى التوبة.",
                reference = "سورة آل عمران، الآية 135."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_006",
                number = 6,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "باب المغفرة مفتوح",
                text = "لا تجعل ذنبك سببًا لليأس من رحمة الله، بل ارجع إليه واسأله المغفرة؛ فقد دعا الله عباده إلى عدم القنوط من رحمته.",
                reference = "سورة الزمر، الآية 53."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_007",
                number = 7,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "لا تيأس مهما كثرت ذنوبك",
                text = "مهما عظمت ذنوب العبد، فلا ينبغي له أن يقنط من رحمة الله، بل يبادر بالتوبة والاستغفار.",
                reference = "سورة الزمر، الآية 53."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_008",
                number = 8,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "المغفرة من صفات الله",
                text = "حين تستغفر، تذكّر أن الله وصف نفسه بالمغفرة والرحمة، وأنه سبحانه يقبل رجوع عباده إليه.",
                reference = "سورة النساء، الآية 110."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_009",
                number = 9,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "الاستغفار رجوع إلى الله",
                text = "ليس الاستغفار مجرد لفظ باللسان، بل هو رجوع إلى الله وطلب لعفوه، ومن كماله أن تصحبه التوبة والعمل الصالح.",
                reference = "سورة هود، الآية 3."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_010",
                number = 10,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "اجمع بين الاستغفار والتوبة",
                text = "القرآن يقرن بين الاستغفار والتوبة؛ فاستغفر ربك وارجع إليه بقلبك وعملك.",
                reference = "سورة هود، الآية 3."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_011",
                number = 11,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "استغفر في أوقات الغفلة",
                text = "من صفات المتقين أنهم يستغفرون بالأسحار، وهو وقت السحر قبيل الفجر؛ فاجعل لك نصيبًا من الاستغفار في خلواتك.",
                reference = "سورة آل عمران، الآية 17."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_012",
                number = 12,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "الاستغفار عبادة في كل وقت",
                text = "الاستغفار ليس مقصورًا على وقت وقوع الذنب، بل هو عبادة يتقرب بها العبد إلى ربه في أوقاته المختلفة.",
                reference = "سورة نوح، الآية 10."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_013",
                number = 13,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "اطلب المغفرة من ربك",
                text = "قال الله تعالى على لسان نوح عليه السلام: «فَقُلْتُ اسْتَغْفِرُوا رَبَّكُمْ إِنَّهُ كَانَ غَفَّارًا».\nتأمل في دعوة نبي الله إلى الاستغفار والرجوع إلى الله.",
                reference = "سورة نوح، الآية 10."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_014",
                number = 14,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "الاستغفار طريق التوبة",
                text = "قال الله تعالى: «وَأَنِ اسْتَغْفِرُوا رَبَّكُمْ ثُمَّ تُوبُوا إِلَيْهِ».\nتأمل كيف جمع القرآن بين طلب المغفرة والتوبة والرجوع إلى الله.",
                reference = "سورة هود، الآية 3."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_015",
                number = 15,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "لا تؤخر التوبة",
                text = "إذا تذكرت ذنبًا أو شعرت بتقصير، فلا تجعل ذلك سببًا للتسويف؛ بادر بالاستغفار والتوبة.",
                reference = "مستفاد من الأمر بالتوبة والاستغفار في سورة هود، الآية 3."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_016",
                number = 16,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "الله يدعوك إلى التوبة",
                text = "التوبة ليست بابًا أغلقه الله في وجهك، بل دعا عباده إلى الرجوع إليه والاستغفار.",
                reference = "سورة المائدة، الآية 74."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_017",
                number = 17,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "لا تستغن عن مغفرة الله",
                text = "مهما اجتهدت في الطاعة، فأنت عبد محتاج إلى مغفرة الله ورحمته، فلا تغتر بعملك.",
                reference = "مستفاد من الأمر بالاستغفار في سورة النصر، الآية 3."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_018",
                number = 18,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "استغفر بعد الطاعة",
                text = "من هدي القرآن أن يُختم العمل بالتسبيح والاستغفار؛ قال الله تعالى: «فَسَبِّحْ بِحَمْدِ رَبِّكَ وَاسْتَغْفِرْهُ».",
                reference = "سورة النصر، الآية 3."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_019",
                number = 19,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "الاستغفار من صفات المتقين",
                text = "ذكر الله المستغفرين بالأسحار في سياق صفات أهل التقوى؛ فاجعل الاستغفار من صفاتك التي تحافظ عليها.",
                reference = "سورة آل عمران، الآية 17."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_020",
                number = 20,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "لا تجعل الذنب يبعدك عن الله",
                text = "إذا أخطأت، فلا تجعل الشيطان يقنعك بالابتعاد عن الله، بل ارجع إليه واطلب مغفرته.",
                reference = "سورة آل عمران، الآية 135."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_021",
                number = 21,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "الاستغفار يحتاج إلى صدق",
                text = "من كمال التوبة أن تكون صادقًا في رجوعك إلى الله، نادمًا على الذنب، عازمًا على تركه.",
                reference = "سورة التحريم، الآية 8."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_022",
                number = 22,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "تب إلى الله توبة نصوحًا",
                text = "قال الله تعالى: «يَا أَيُّهَا الَّذِينَ آمَنُوا تُوبُوا إِلَى اللَّهِ تَوْبَةً نَصُوحًا».\nفلا تكتف بتكرار الكلمات، بل اجعل قلبك صادقًا في الرجوع إلى الله.",
                reference = "سورة التحريم، الآية 8."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_023",
                number = 23,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "استشعر حاجتك إلى الله",
                text = "كلما استغفرت، تذكّر أنك عبد ضعيف، تحتاج إلى عفو الله ومغفرته في كل وقت.",
                reference = "معنى تربوي مستفاد من مشروعية الاستغفار في القرآن."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_024",
                number = 24,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "لا تغتر بسلامة الظاهر",
                text = "قد يخطئ الإنسان في خلوته أو في علانيته، وهو محتاج في كل الأحوال إلى مراقبة الله والاستغفار والتوبة.",
                reference = "معنى تربوي مستفاد من سورة آل عمران، الآية 135."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_025",
                number = 25,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "الاستغفار تجديد للعهد مع الله",
                text = "كلما استغفرت، جدد في قلبك رغبتك في طاعة الله وابتعادك عن معصيته، واجعل استغفارك بداية إصلاح لا مجرد تكرار للسان.",
                reference = "معنى تربوي مستفاد من سورة التحريم، الآية 8."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_026",
                number = 26,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "لا تحتقر ذنبك",
                text = "لا تتعامل مع الذنب باستهانة، بل اعترف بخطئك واستغفر الله، ولا تيأس في الوقت نفسه من رحمته.",
                reference = "سورة آل عمران، الآية 135، وسورة الزمر، الآية 53."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_027",
                number = 27,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "المغفرة فضل من الله",
                text = "مغفرة الله ليست ثمنًا تدفعه بعدد معين من الكلمات، بل هي فضل من الله ورحمته، فاسأله إياها بصدق وإخلاص.",
                reference = "معنى مستفاد من سورة آل عمران، الآية 136."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_028",
                number = 28,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "استغفر وأصلح عملك",
                text = "لا تجعل الاستغفار منفصلًا عن حياتك؛ إذا استغفرت من تقصير، فاسعَ إلى إصلاح ما تستطيع من عملك.",
                reference = "معنى تربوي مستفاد من سورة هود، الآية 3."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_029",
                number = 29,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "الاستغفار يذكّرك بالآخرة",
                text = "تذكّر وأنت تستغفر أنك ستلقى الله، وأنك تحتاج إلى رحمته ومغفرته، فاستعد للقائه بالتوبة والعمل الصالح.",
                reference = "معنى تربوي مستفاد من عموم آيات التوبة والمغفرة."
            ),
            IstighfarMeaning(
                id = "${BATCH_ID}_030",
                number = 30,
                batchId = BATCH_ID,
                batchNumber = BATCH_NUMBER,
                title = "اجعل الاستغفار بداية جديدة",
                text = "لا تجعل نهاية استغفارك مجرد انتهاء العدّاد؛ اجعله بداية لعهد جديد مع الله، تحافظ فيه على الطاعة وتجاهد نفسك عن المعصية.",
                reference = "معنى تربوي مستفاد من سورة التحريم، الآية 8."
            )
        )
    )
}

/**
 * Modular registry and progression engine for Istighfar meanings.
 * Future batches can be appended to [registeredBatches] without modifying display logic.
 */
object IstighfarMeaningsLibrary {
    const val ISTIGHFAR_PER_MEANING = 100L
    private val BIG_INTERVAL: BigInteger = BigInteger.valueOf(ISTIGHFAR_PER_MEANING)

    val registeredBatches: List<IstighfarMeaningBatch> = listOf(
        IstighfarBatch01.batch
    )

    val allMeanings: List<IstighfarMeaning> by lazy {
        val seenIds = HashSet<String>()
        val seenNumbers = HashSet<Int>()
        registeredBatches
            .flatMap { it.meanings }
            .sortedBy { it.number }
            .filter { item ->
                item.id.isNotBlank() &&
                    item.number > 0 &&
                    seenIds.add(item.id) &&
                    seenNumbers.add(item.number)
            }
    }

    fun hasDuplicatesInRawBatches(): Boolean {
        val raw = registeredBatches.flatMap { it.meanings }
        val uniqueIds = raw.map { it.id }.toSet()
        val uniqueNumbers = raw.map { it.number }.toSet()
        return uniqueIds.size != raw.size || uniqueNumbers.size != raw.size
    }

    /**
     * Returns the current 100-istighfar milestone index (e.g., 0 for 0..99, 1 for 100..199, 30 for 3000..3099).
     */
    fun milestoneForCount(totalIstighfarAllGoals: BigInteger): Long {
        if (totalIstighfarAllGoals < BIG_INTERVAL) return 0L
        val slot = totalIstighfarAllGoals.divide(BIG_INTERVAL)
        val maxLong = BigInteger.valueOf(Long.MAX_VALUE)
        return slot.min(maxLong).toLong()
    }

    fun eligibleMeaningSlot(totalIstighfarAllGoals: BigInteger): Long =
        milestoneForCount(totalIstighfarAllGoals)

    /**
     * Returns the next unshown meaning ONLY when [newTotalIstighfar] actually crosses
     * a new multiple of [ISTIGHFAR_PER_MEANING] beyond both [previousTotalIstighfar]
     * and [lastTriggeredMilestone]. Prevents catch-up spam on existing high counters
     * (e.g., 3022 -> 3023 stays silent until 3100).
     */
    fun meaningOnMilestoneCrossed(
        previousTotalIstighfar: BigInteger,
        newTotalIstighfar: BigInteger,
        lastTriggeredMilestone: Long,
        shownMeaningIds: Set<String>,
        meanings: List<IstighfarMeaning> = allMeanings
    ): Pair<IstighfarMeaning, Long>? {
        if (newTotalIstighfar <= previousTotalIstighfar) return null
        val prevMilestone = milestoneForCount(previousTotalIstighfar)
        val newMilestone = milestoneForCount(newTotalIstighfar)
        val effectiveGate = maxOf(prevMilestone, lastTriggeredMilestone.coerceAtLeast(0L))
        if (newMilestone <= effectiveGate) return null
        val nextMeaning = meanings.firstOrNull { it.id !in shownMeaningIds } ?: return null
        return nextMeaning to newMilestone
    }

    fun nextUnshownEligibleMeaning(
        totalIstighfarAllGoals: BigInteger,
        shownMeaningIds: Set<String>,
        meanings: List<IstighfarMeaning> = allMeanings
    ): IstighfarMeaning? {
        val maxEligibleNumber = milestoneForCount(totalIstighfarAllGoals)
        if (maxEligibleNumber <= 0L) return null
        return meanings.firstOrNull { meaning ->
            meaning.number.toLong() <= maxEligibleNumber && meaning.id !in shownMeaningIds
        }
    }

    fun nextMeaningThreshold(
        shownMeaningIds: Set<String>,
        meanings: List<IstighfarMeaning> = allMeanings,
        totalIstighfarAllGoals: BigInteger = BigInteger.ZERO
    ): Long? {
        val hasRemaining = meanings.any { it.id !in shownMeaningIds }
        if (!hasRemaining) return null
        val currentMilestone = milestoneForCount(totalIstighfarAllGoals)
        return (currentMilestone + 1L) * ISTIGHFAR_PER_MEANING
    }

    fun serializeShownIds(ids: Set<String>): String {
        val arr = JSONArray()
        ids.sorted().forEach { arr.put(it) }
        return arr.toString()
    }

    fun parseShownIds(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return try {
            val arr = JSONArray(raw)
            val out = LinkedHashSet<String>(arr.length())
            for (i in 0 until arr.length()) {
                val id = arr.optString(i, "").trim()
                if (id.isNotEmpty()) out.add(id)
            }
            out
        } catch (_: Exception) {
            emptySet()
        }
    }
}
