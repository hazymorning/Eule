package io.github.hazymorning.balm.content

import java.security.MessageDigest

/**
 * The stylesheet and the script of the Home style: flat tiles and cards in quiet tones, sheets that open from the
 * bottom and a menu bar, for day and night.
 */
object HomeStyle {
    /**
     * The stylesheet and the script as earlier versions of the app wrote them into libraries, by the SHA-256 of their
     * text. A block that is still one of them, never changed by its owner, takes the current version when the app
     * starts, so that the default design and its fixes reach dashboards made before. When the stylesheet or the script
     * changes, the hash of the version it replaces joins these.
     */
    private val EARLIER_STYLESHEETS = setOf(
        "86786cc49b693bb11ba6a9a8b09d0352e7003a5f2a89232783e6f189d3093456",
        "abd20a8fbf70bdc7d1882ae06c67a408238aab7e3be208d5683dedbdf22bdbb2",
        "7397c1f0c65b7ffe152fde093d7f44a781a3a733fac2ef74871d1c79fc8d5270",
        "2191e55d0e0a445fe52719bd59466730fff4e69db9522c2438031208357b27f5",
    )
    private val EARLIER_SCRIPTS = setOf(
        "d792211cc2c6e9ba27748829088a86800f5c532e68279542f45cd306a483e485",
        "99e19493d9ff530494feab2b1bf8ca3e6962377e8f37b54e03ea4337c3c263a8",
        "72a8b51c24eea2727082a297644efd79e3618eb0cdfd6347b338bbb3dc14be45",
        "3da66ce958a672c6e23a3589c01cedde1abd082f02396d64addc1176f053a5b4",
        "879d3d04b019a253f06669e1e8d6329ee05b9fc1dbb931d245588aaa5b1be590",
    )

    /** The current text for [content] when it is an earlier version of the stylesheet or the script, unchanged. */
    fun renewal(content: String): String? {
        if (!content.startsWith(STYLESHEET_START) && !content.startsWith(SCRIPT_START)) return null
        val hash = MessageDigest.getInstance("SHA-256").digest(content.toByteArray()).joinToString("") { "%02x".format(it) }
        return when (hash) {
            in EARLIER_STYLESHEETS -> STYLESHEET
            in EARLIER_SCRIPTS -> SCRIPT
            else -> null
        }?.takeIf { it != content }
    }

    private const val STYLESHEET_START = "/*\n * Home style:"
    private const val SCRIPT_START = "// Home script:"

    /** Material Symbols, outlined, and filled where a device that is on shows the filled one; the app shows them too. */
    val ICONS = mapOf(
        "lightbulb" to "M480-80q-33 0-56.5-23.5T400-160h160q0 33-23.5 56.5T480-80ZM320-200v-80h320v80H320Zm10-120q-69-41" +
            "-109.5-110T180-580q0-125 87.5-212.5T480-880q125 0 212.5 87.5T780-580q0 81-40.5 150T630-320H330Zm" +
            "24-80h252q45-32 69.5-79T700-580q0-92-64-156t-156-64q-92 0-156 64t-64 156q0 54 24.5 101t69.5 79Zm" +
            "126 0Z",
        "lightbulb-on" to "M480-80q-33 0-56.5-23.5T400-160h160q0 33-23.5 56.5T480-80ZM320-200v-80h320v80H320Zm10-120q-69-41" +
            "-109.5-110T180-580q0-125 87.5-212.5T480-880q125 0 212.5 87.5T780-580q0 81-40.5 150T630-320H330Z",
        "toggle" to "M280-240q-100 0-170-70T40-480q0-100 70-170t170-70h400q100 0 170 70t70 170q0 100-70 170t-170 70H280Zm0-80h4" +
            "00q66 0 113-47t47-113q0-66-47-113t-113-47H280q-66 0-113 47t-47 113q0 66 47 113t113 47Zm400-40q50 0 8" +
            "5-35t35-85q0-50-35-85t-85-35q-50 0-85 35t-35 85q0 50 35 85t85 35ZM480-480Z",
        "toggle-on" to "M280-240q-100 0-170-70T40-480q0-100 70-170t170-70h400q100 0 170 70t70 170q0 100-70 170t-170 70H280Zm40" +
            "0-120q50 0 85-35t35-85q0-50-35-85t-85-35q-50 0-85 35t-35 85q0 50 35 85t85 35Z",
        "power" to "M360-240h240v-108l-120-120-120 120v108Zm-80 80v-220l120-120v-140h-80v-160h80v120h80v-120h80v120h80v120h80v" +
            "160h-80v140l120 120v220H280Zm80-80h240-240Z",
        "power-on" to "M280-160v-220l120-120v-140h-80v-160h80v120h80v-120h80v120h80v120h80v160h-80v140l120 120v220H280Z",
        "fan" to "M424-80q-51 0-77.5-30.5T320-180q0-26 11.5-50.5T367-271q22-14 35.5-36t18.5-47l-12-6q-6-3-11-7l-92 33q-17 6-33" +
            " 10t-33 4q-63 0-111-55.5T80-536q0-51 30.5-77.5T179-640q26 0 51 11.5t41 35.5q14 22 36 35.5t47 18.5l6-12" +
            "q3-6 7-11l-33-92q-6-17-10-33t-4-32q0-64 55.5-112T536-880q51 0 77.5 30.5T640-781q0 26-11.5 51T593-689q-" +
            "22 14-35.5 36T539-606l12 6q6 3 11 7l92-34q17-6 32.5-9.5T719-640q81 0 121 67t40 149q0 51-32 77.5T777-32" +
            "0q-25 0-48.5-11.5T689-367q-14-22-36-35.5T606-421l-6 12q-3 6-7 11l33 92q6 16 10 30.5t4 30.5q1 65-54 115" +
            "T424-80Zm56-340q25 0 42.5-17.5T540-480q0-25-17.5-42.5T480-540q-25 0-42.5 17.5T420-480q0 25 17.5 42.5T4" +
            "80-420Zm-46-192q6-2 12-3.5t12-2.5q10-42 32-79t58-61q9-6 14.5-15t5.5-20q0-15-9-21.5t-23-6.5q-47 0-81 33" +
            ".5T420-704q0 18 3.5 33.5T434-612ZM240-400q14 0 33-7l99-35q-2-6-3.5-12t-2.5-12q-42-10-79-32.5T226-557q" +
            "-6-8-14-14.5t-19-8.5q-24 0-28.5 18t-4.5 27q0 64 25 99.5t55 35.5Zm184 240q47 0 81.5-33.5T540-260q0-17-1" +
            "1-46l-35-99q-6 2-12 3.5t-12 2.5q-10 42-32 79t-58 61q-9 6-14.5 15t-5.5 20q0 13 9 21.5t21 3.5Zm353-240q2" +
            "4 0 33.5-20.5T800-424q0-64-31-100t-50-36q-11 0-21 2.5t-21 6.5l-89 32q2 6 4 12t3 12q42 10 78.5 32t60.5 " +
            "58q6 9 15 14.5t20 5.5Z",
        "fan-on" to "M424-80q-51 0-77.5-30.5T320-180q0-26 11.5-50.5T367-271q22-14 35.5-36t18.5-47l-12-6q-6-3-11-7l-92 33q-17" +
            " 6-33 10t-33 4q-63 0-111-55.5T80-536q0-51 30.5-77.5T179-640q26 0 51 11.5t41 35.5q14 22 36 35.5t47 18.5" +
            "l6-12q3-6 7-11l-33-92q-6-17-10-33t-4-32q0-64 55.5-112T536-880q51 0 77.5 30.5T640-781q0 26-11.5 51T593-" +
            "689q-22 14-35.5 36T539-606l12 6q6 3 11 7l92-34q17-6 32.5-9.5T719-640q81 0 121 67t40 149q0 51-32 77.5T7" +
            "77-320q-25 0-48.5-11.5T689-367q-14-22-36-35.5T606-421l-6 12q-3 6-7 11l33 92q6 16 10 30.5t4 30.5q1 65-5" +
            "4 115T424-80Zm56-340q25 0 42.5-17.5T540-480q0-25-17.5-42.5T480-540q-25 0-42.5 17.5T420-480q0 25 17.5 4" +
            "2.5T480-420Z",
        "thermostat" to "M480-80q-83 0-141.5-58.5T280-280q0-48 21-89.5t59-70.5v-320q0-50 35-85t85-35q50 0 85 35t35 85v320q38 2" +
            "9 59 70.5t21 89.5q0 83-58.5 141.5T480-80Zm-40-440h80v-40h-40v-40h40v-80h-40v-40h40v-40q0-17-11.5-28." +
            "5T480-800q-17 0-28.5 11.5T440-760v240Z",
        "temperature" to "M480-80q-83 0-141.5-58.5T280-280q0-48 21-89.5t59-70.5v-320q0-50 35-85t85-35q50 0 85 35t35 85v320q38 2" +
            "9 59 70.5t21 89.5q0 83-58.5 141.5T480-80Zm0-80q50 0 85-35t35-85q0-29-12.5-54T552-376l-32-24v-360q0-1" +
            "7-11.5-28.5T480-800q-17 0-28.5 11.5T440-760v360l-32 24q-23 17-35.5 42T360-280q0 50 35 85t85 35Zm0-120Z",
        "humidity" to "M580-240q25 0 42.5-17.5T640-300q0-25-17.5-42.5T580-360q-25 0-42.5 17.5T520-300q0 25 17.5 42.5T580-240Zm" +
            "-202-2 260-260-56-56-260 260 56 56Zm2-198q25 0 42.5-17.5T440-500q0-25-17.5-42.5T380-560q-25 0-42.5 1" +
            "7.5T320-500q0 25 17.5 42.5T380-440ZM480-80q-137 0-228.5-94T160-408q0-100 79.5-217.5T480-880q161 137 " +
            "240.5 254.5T800-408q0 140-91.5 234T480-80Zm0-80q104 0 172-70.5T720-408q0-73-60.5-165T480-774Q361-665" +
            " 300.5-573T240-408q0 107 68 177.5T480-160Zm0-320Z",
        "sensor" to "M197-197q-54-55-85.5-127.5T80-480q0-84 31.5-156.5T197-763l57 57q-44 44-69 102t-25 124q0 67 25 125t69 101l" +
            "-57 57Zm113-113q-32-33-51-76.5T240-480q0-51 19-94.5t51-75.5l57 57q-22 22-34.5 51T320-480q0 33 12.5 62" +
            "t34.5 51l-57 57Zm170-90q-33 0-56.5-23.5T400-480q0-33 23.5-56.5T480-560q33 0 56.5 23.5T560-480q0 33-2" +
            "3.5 56.5T480-400Zm170 90-57-57q22-22 34.5-51t12.5-62q0-33-12.5-62T593-593l57-57q32 32 51 75.5t19 94." +
            "5q0 50-19 93.5T650-310Zm113 113-57-57q44-44 69-102t25-124q0-67-25-125t-69-101l57-57q54 54 85.5 126.5" +
            "T880-480q0 83-31.5 155.5T763-197Z",
        "palette" to "M480-80q-82 0-155-31.5t-127.5-86Q143-252 111.5-325T80-480q0-83 32.5-156t88-127Q256-817 330-848.5T488-880" +
            "q80 0 151 27.5t124.5 76q53.5 48.5 85 115T880-518q0 115-70 176.5T640-280h-74q-9 0-12.5 5t-3.5 11q0 12 " +
            "15 34.5t15 51.5q0 50-27.5 74T480-80Zm0-400Zm-220 40q26 0 43-17t17-43q0-26-17-43t-43-17q-26 0-43 17t-1" +
            "7 43q0 26 17 43t43 17Zm120-160q26 0 43-17t17-43q0-26-17-43t-43-17q-26 0-43 17t-17 43q0 26 17 43t43 17" +
            "Zm200 0q26 0 43-17t17-43q0-26-17-43t-43-17q-26 0-43 17t-17 43q0 26 17 43t43 17Zm120 160q26 0 43-17t17" +
            "-43q0-26-17-43t-43-17q-26 0-43 17t-17 43q0 26 17 43t43 17ZM480-160q9 0 14.5-5t5.5-13q0-14-15-33t-15-5" +
            "7q0-42 29-67t71-25h70q66 0 113-38.5T800-518q0-121-92.5-201.5T488-800q-136 0-232 93t-96 227q0 133 93.5" +
            " 226.5T480-160Z",
        "play" to "M320-200v-560l440 280-440 280Zm80-280Zm0 134 210-134-210-134v268Z",
        "pause" to "M520-200v-560h240v560H520Zm-320 0v-560h240v560H200Zm400-80h80v-400h-80v400Zm-320 0h80v-400h-80v400Zm0-400" +
            "v400-400Zm320 0v400-400Z",
        "previous" to "M220-240v-480h80v480h-80Zm520 0L380-480l360-240v480Zm-80-240Zm0 90v-180l-136 90 136 90Z",
        "next" to "M660-240v-480h80v480h-80Zm-440 0v-480l360 240-360 240Zm80-240Zm0 90 136-90-136-90v180Z",
        "volume" to "M560-131v-82q90-26 145-100t55-168q0-94-55-168T560-749v-82q124 28 202 125.5T840-481q0 127-78 224.5T560-131" +
            "ZM120-360v-240h160l200-200v640L280-360H120Zm440 40v-322q47 22 73.5 66t26.5 96q0 51-26.5 94.5T560-320Z" +
            "M400-606l-86 86H200v80h114l86 86v-252ZM300-480Z",
        "music" to "M400-120q-66 0-113-47t-47-113q0-66 47-113t113-47q23 0 42.5 5.5T480-418v-422h240v160H560v400q0 66-47 113t-1" +
            "13 47Z",
        "camera" to "M160-160q-33 0-56.5-23.5T80-240v-480q0-33 23.5-56.5T160-800h480q33 0 56.5 23.5T720-720v180l160-160v440L72" +
            "0-420v180q0 33-23.5 56.5T640-160H160Zm0-80h480v-480H160v480Zm0 0v-480 480Z",
        "home" to "M240-200h120v-240h240v240h120v-360L480-740 240-560v360Zm-80 80v-480l320-240 320 240v480H520v-240h-80v240H16" +
            "0Zm320-350Z",
        "home-on" to "M160-120v-480l320-240 320 240v480H560v-280H400v280H160Z",
        "close" to "m256-200-56-56 224-224-224-224 56-56 224 224 224-224 56 56-224 224 224 224-56 56-224-224-224 224Z",
        "add" to "M440-440H200v-80h240v-240h80v240h240v80H520v240h-80v-240Z",
        "remove" to "M200-440v-80h560v80H200Z",
        "script" to "m380-300 280-180-280-180v360ZM480-80q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763" +
            "q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127" +
            " 85.5T480-80Zm0-80q134 0 227-93t93-227q0-134-93-227t-227-93q-134 0-227 93t-93 227q0 134 93 227t227 93" +
            "Zm0-320Z",
        "tv" to "M320-120v-80H160q-33 0-56.5-23.5T80-280v-480q0-33 23.5-56.5T160-840h640q33 0 56.5 23.5T880-760v4" +
            "80q0 33-23.5 56.5T800-200H640v80H320ZM160-280h640v-480H160v480Zm0 0v-480 480Z",
        "speaker" to "M680-80H280q-33 0-56.5-23.5T200-160v-640q0-33 23.5-56.5T280-880h400q33 0 56.5 23.5T760-800v640q0" +
            " 33-23.5 56.5T680-80Zm0-80v-640H280v640h400ZM480-600q33 0 56.5-23.5T560-680q0-33-23.5-56.5T480-7" +
            "60q-33 0-56.5 23.5T400-680q0 33 23.5 56.5T480-600Zm0 400q66 0 113-47t47-113q0-66-47-113t-113-47q" +
            "-66 0-113 47t-47 113q0 66 47 113t113 47Zm0-80q-33 0-56.5-23.5T400-360q0-33 23.5-56.5T480-440q33 " +
            "0 56.5 23.5T560-360q0 33-23.5 56.5T480-280ZM280-800v640-640Z",
        "window" to "M240-80q-33 0-56.5-23.5T160-160v-640q0-33 23.5-56.5T240-880h480q33 0 56.5 23.5T800-800v640q0 33-" +
            "23.5 56.5T720-80H240Zm0-440h160v-40h160v40h160v-280H240v280Zm0 80v280h480v-280H240Zm0 280h480-48" +
            "0Z",
        "door" to "M160-80v-720q0-33 23.5-56.5T240-880h480q33 0 56.5 23.5T800-800v720H160Zm80-80h480v-640H240v640Zm" +
            "380-260q25 0 42.5-17.5T680-480q0-25-17.5-42.5T620-540q-25 0-42.5 17.5T560-480q0 25 17.5 42.5T620" +
            "-420ZM240-160v-640 640Z",
        "motion" to "M160-80q-33 0-56.5-23.5T80-160v-160h80v160h160v80H160ZM80-640v-160q0-33 23.5-56.5T160-880h160v80" +
            "H160v160H80Zm360 436q-92-14-157-79t-79-157h80q12 59 54.5 101.5T440-284v80ZM204-520q14-92 79-157." +
            "5T440-756v80q-59 12-101.5 54.5T284-520h-80Zm276 120q-33 0-56.5-23.5T400-480q0-34 23.5-57t56.5-23" +
            "q34 0 57 23t23 57q0 33-23 56.5T480-400Zm40 196v-80q59-12 101.5-54.5T676-440h80q-13 92-78.5 157T5" +
            "20-204Zm156-316q-12-59-54.5-101.5T520-676v-80q92 14 157.5 79T756-520h-80ZM640-80v-80h160v-160h80" +
            "v160q0 33-23.5 56.5T800-80H640Zm160-560v-160H640v-80h160q33 0 56.5 23.5T880-800v160h-80Z",
        "timer" to "M360-840v-80h240v80H360Zm80 440h80v-240h-80v240Zm40 320q-74 0-139.5-28.5T226-186q-49-49-77.5-114" +
            ".5T120-440q0-74 28.5-139.5T226-694q49-49 114.5-77.5T480-800q62 0 119 20t107 58l56-56 56 56-56 56" +
            "q38 50 58 107t20 119q0 74-28.5 139.5T734-186q-49 49-114.5 77.5T480-80Zm0-80q116 0 198-82t82-198q" +
            "0-116-82-198t-198-82q-116 0-198 82t-82 198q0 116 82 198t198 82Zm0-280Z",
        "schedule" to "m612-292 56-56-148-148v-184h-80v216l172 172ZM480-80q-83 0-156-31.5T197-197q-54-54-85.5-127T80-48" +
            "0q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83" +
            "-31.5 156T763-197q-54 54-127 85.5T480-80Zm0-400Zm0 320q133 0 226.5-93.5T800-480q0-133-93.5-226.5" +
            "T480-800q-133 0-226.5 93.5T160-480q0 133 93.5 226.5T480-160Z",
        "calendar" to "M200-80q-33 0-56.5-23.5T120-160v-560q0-33 23.5-56.5T200-800h40v-80h80v80h320v-80h80v80h40q33 0 5" +
            "6.5 23.5T840-720v560q0 33-23.5 56.5T760-80H200Zm0-80h560v-400H200v400Zm0-480h560v-80H200v80Zm0 0" +
            "v-80 80Z",
        "person" to "M480-480q-66 0-113-47t-47-113q0-66 47-113t113-47q66 0 113 47t47 113q0 66-47 113t-113 47ZM160-160" +
            "v-112q0-34 17.5-62.5T224-378q62-31 126-46.5T480-440q66 0 130 15.5T736-378q29 15 46.5 43.5T800-27" +
            "2v112H160Zm80-80h480v-32q0-11-5.5-20T700-306q-54-27-109-40.5T480-360q-56 0-111 13.5T260-306q-9 5" +
            "-14.5 14t-5.5 20v32Zm240-320q33 0 56.5-23.5T560-640q0-33-23.5-56.5T480-720q-33 0-56.5 23.5T400-6" +
            "40q0 33 23.5 56.5T480-560Zm0-80Zm0 400Z",
        "sunny" to "M440-760v-160h80v160h-80Zm266 110-55-55 112-115 56 57-113 113Zm54 210v-80h160v80H760ZM440-40v-16" +
            "0h80v160h-80ZM254-652 140-763l57-56 113 113-56 54Zm508 512L651-255l54-54 114 110-57 59ZM40-440v-" +
            "80h160v80H40Zm157 300-56-57 112-112 29 27 29 28-114 114Zm283-100q-100 0-170-70t-70-170q0-100 70-" +
            "170t170-70q100 0 170 70t70 170q0 100-70 170t-170 70Zm0-80q66 0 113-47t47-113q0-66-47-113t-113-47" +
            "q-66 0-113 47t-47 113q0 66 47 113t113 47Zm0-160Z",
        "partly-cloudy" to "M440-760v-160h80v160h-80Zm266 110-56-56 113-114 56 57-113 113Zm54 210v-80h160v80H760Zm3 299L650-" +
            "254l56-56 114 112-57 57ZM254-650 141-763l57-57 112 114-56 56Zm-14 450h180q25 0 42.5-17.5T480-260" +
            "q0-25-17-42.5T421-320h-51l-20-48q-14-33-44-52.5T240-440q-50 0-85 35t-35 85q0 50 35 85t85 35Zm0 8" +
            "0q-83 0-141.5-58.5T40-320q0-83 58.5-141.5T240-520q60 0 109.5 32.5T423-400q58 0 97.5 43T560-254q-" +
            "2 57-42.5 95.5T420-120H240Zm320-134q-5-20-10-39t-10-39q45-19 72.5-59t27.5-89q0-66-47-113t-113-47" +
            "q-60 0-105 39t-53 99q-20-5-41-9t-41-9q14-88 82.5-144T480-720q100 0 170 70t70 170q0 77-44 138.5T5" +
            "60-254Zm-79-226Z",
        "cloudy" to "M260-160q-91 0-155.5-63T40-377q0-78 47-139t123-78q25-92 100-149t170-57q117 0 198.5 81.5T760-520q" +
            "69 8 114.5 59.5T920-340q0 75-52.5 127.5T740-160H260Zm0-80h480q42 0 71-29t29-71q0-42-29-71t-71-29" +
            "h-60v-80q0-83-58.5-141.5T480-720q-83 0-141.5 58.5T280-520h-20q-58 0-99 41t-41 99q0 58 41 99t99 4" +
            "1Zm220-240Z",
        "rainy" to "M558-84q-15 8-30.5 2.5T504-102l-60-120q-8-15-2.5-30.5T462-276q15-8 30.5-2.5T516-258l60 120q8 15 " +
            "2.5 30.5T558-84Zm240 0q-15 8-30.5 2.5T744-102l-60-120q-8-15-2.5-30.5T702-276q15-8 30.5-2.5T756-2" +
            "58l60 120q8 15 2.5 30.5T798-84Zm-480 0q-15 8-30.5 2.5T264-102l-60-120q-8-15-2.5-30.5T222-276q15-" +
            "8 30.5-2.5T276-258l60 120q8 15 2.5 30.5T318-84Zm-18-236q-91 0-155.5-64.5T80-540q0-83 55-145t136-" +
            "73q32-57 87.5-89.5T480-880q90 0 156.5 57.5T717-679q69 6 116 57t47 122q0 75-52.5 127.5T700-320H30" +
            "0Zm0-80h400q42 0 71-29t29-71q0-42-29-71t-71-29h-60v-40q0-66-47-113t-113-47q-48 0-87.5 26T333-704" +
            "l-10 24h-25q-57 2-97.5 42.5T160-540q0 58 41 99t99 41Zm180-200Z",
        "snowy" to "M260-200q-21 0-35.5-14.5T210-250q0-21 14.5-35.5T260-300q21 0 35.5 14.5T310-250q0 21-14.5 35.5T26" +
            "0-200ZM380-80q-21 0-35.5-14.5T330-130q0-21 14.5-35.5T380-180q21 0 35.5 14.5T430-130q0 21-14.5 35" +
            ".5T380-80Zm120-120q-21 0-35.5-14.5T450-250q0-21 14.5-35.5T500-300q21 0 35.5 14.5T550-250q0 21-14" +
            ".5 35.5T500-200Zm240 0q-21 0-35.5-14.5T690-250q0-21 14.5-35.5T740-300q21 0 35.5 14.5T790-250q0 2" +
            "1-14.5 35.5T740-200ZM620-80q-21 0-35.5-14.5T570-130q0-21 14.5-35.5T620-180q21 0 35.5 14.5T670-13" +
            "0q0 21-14.5 35.5T620-80ZM300-360q-91 0-155.5-64.5T80-580q0-83 55-145t136-73q32-57 87.5-89.5T480-" +
            "920q90 0 156.5 57.5T717-719q69 6 116 57t47 122q0 75-52.5 127.5T700-360H300Zm0-80h400q42 0 71-29t" +
            "29-71q0-42-29-71t-71-29h-60v-40q0-66-47-113t-113-47q-48 0-87.5 26T333-744l-10 24h-25q-57 2-97.5 " +
            "42.5T160-580q0 58 41 99t99 41Zm180-100Z",
        "lightning" to "m462 0 94-107-80-40 116-133h106l-94 107 80 40L568 0H462ZM222 0l94-107-80-40 116-133h106l-94 107 " +
            "80 40L328 0H222Zm78-320q-91 0-155.5-64.5T80-540q0-83 55-145t136-73q32-57 87.5-89.5T480-880q90 0 " +
            "156.5 57.5T717-679q69 6 116 57t47 122q0 75-52.5 127.5T700-320H300Zm0-80h400q42 0 71-29t29-71q0-4" +
            "2-29-71t-71-29h-60v-40q0-66-47-113t-113-47q-48 0-87.5 26T333-704l-10 24h-25q-57 2-97.5 42.5T160-" +
            "540q0 58 41 99t99 41Zm180-200Z",
        "fog" to "M720-200q-17 0-28.5-11.5T680-240q0-17 11.5-28.5T720-280q17 0 28.5 11.5T760-240q0 17-11.5 28.5T72" +
            "0-200ZM280-80q-17 0-28.5-11.5T240-120q0-17 11.5-28.5T280-160q17 0 28.5 11.5T320-120q0 17-11.5 28" +
            ".5T280-80Zm-40-120q-17 0-28.5-11.5T200-240q0-17 11.5-28.5T240-280h360q17 0 28.5 11.5T640-240q0 1" +
            "7-11.5 28.5T600-200H240ZM400-80q-17 0-28.5-11.5T360-120q0-17 11.5-28.5T400-160h280q17 0 28.5 11." +
            "5T720-120q0 17-11.5 28.5T680-80H400ZM300-320q-91 0-155.5-64.5T80-540q0-83 55-145t136-73q32-57 87" +
            ".5-89.5T480-880q90 0 156.5 57.5T717-679q69 6 116 57t47 122q0 75-52.5 127.5T700-320H300Zm0-80h400" +
            "q42 0 71-29t29-71q0-42-29-71t-71-29h-60v-40q0-66-47-113t-113-47q-48 0-87.5 26T333-704l-10 24h-25" +
            "q-57 2-97.5 42.5T160-540q0 58 41 99t99 41Zm180-200Z",
        "clear-night" to "M524-40q-84 0-157.5-32t-128-86.5Q184-213 152-286.5T120-444q0-146 93-257.5T450-840q-18 99 11 193." +
            "5T561-481q71 71 165.5 100T920-370q-26 144-138 237T524-40Zm0-80q88 0 163-44t118-121q-86-8-163-43." +
            "5T504-425q-61-61-97-138t-43-163q-77 43-120.5 118.5T200-444q0 135 94.5 229.5T524-120Zm-20-305Z",
        "devices" to "M120-520v-320h320v320H120Zm0 400v-320h320v320H120Zm400-400v-320h320v320H520Zm0 400v-320h320v320H" +
            "520ZM200-600h160v-160H200v160Zm400 0h160v-160H600v160Zm0 400h160v-160H600v160Zm-400 0h160v-160H2" +
            "00v160Zm400-400Zm0 240Zm-240 0Zm0-240Z",
        "star" to "m354-287 126-76 126 77-33-144 111-96-146-13-58-136-58 135-146 13 111 97-33 143ZM233-120l65-281L8" +
            "0-590l288-25 112-265 112 265 288 25-218 189 65 281-247-149-247 149Zm247-350Z",
        "star-on" to "m233-120 65-281L80-590l288-25 112-265 112 265 288 25-218 189 65 281-247-149-247 149Z",
        "vacuum" to "M160-80q-50 0-85-35t-35-85q0-50 35-85t85-35q50 0 85 35t35 85q0 50-35 85t-85 35Zm0-80q17 0 28.5-1" +
            "1.5T200-200q0-17-11.5-28.5T160-240q-17 0-28.5 11.5T120-200q0 17 11.5 28.5T160-160Zm160 80q14-18 " +
            "22.5-37.5T356-160h84v-280q0-33-23.5-56.5T360-520H160v120q-21 0-41.5 4T80-384v-216h120v-136q0-77 " +
            "53.5-130.5T384-920q56 0 102 30.5t68 81.5l273 648h93v80H640v-80h100L481-776q-12-29-38.5-46.5T384-" +
            "840q-44 0-74 30t-30 74v136h80q66 0 113 47t47 113v360H320Zm-20-260Z",
        "air-purifier" to "M120-120v-600q0-50 35-85t85-35h160q50 0 85 35t35 85v600H120Zm280-240h40v-200h-40v200ZM200-200h24" +
            "0v-80h-40q-33 0-56.5-23.5T320-360v-200q0-33 23.5-56.5T400-640h40v-80q0-17-11.5-28.5T400-760H240q" +
            "-17 0-28.5 11.5T200-720v520Zm488-217q-26 0-51-7t-49-18l25-76q20 9 39.5 15t36.5 6q12 0 24-4t25-12" +
            "q24-17 48-23t46-6q25 0 51.5 6.5T933-518l-25 76q-23-8-42.5-14t-33.5-6q-12 0-26.5 4.5T775-442q-21 " +
            "14-42.5 19.5T688-417Zm1-156q-26 0-52-7t-49-18l25-76q26 11 44 16t32 5q12 0 24-3.5t25-12.5q25-17 4" +
            "8.5-23t45.5-6q25 0 50 6.5t51 17.5l-25 76q-26-9-44-14.5t-32-5.5q-13 0-26.5 4T775-598q-18 13-40.5 " +
            "19t-45.5 6Zm0 312q-26 0-51.5-7T588-286l25-76q22 10 41 15.5t35 5.5q12 0 24-3.5t25-12.5q23-16 49-2" +
            "2.5t46-6.5q25 0 51 7t49 17l-25 76q-26-9-44.5-14.5T832-306q-14 0-28.5 4.5T775-286q-17 12-39.5 18." +
            "5T689-261Zm-249 61v-528.5 8.5-8.5V-200Z",
        "candle" to "M240-160h480q17 0 28.5-11.5T760-200H200q0 17 11.5 28.5T240-160Zm240-480q-48 0-80-33.5T370-755q2-" +
            "52 36.5-91.5T480-920q39 34 73.5 73.5T590-755q2 48-30 81.5T480-640Zm-40 360h80v-240h-80v240Zm40-4" +
            "40q13 0 21.5-9t8.5-22q0-17-9.5-31T480-809q-11 13-20.5 27t-9.5 31q0 13 8.5 22t21.5 9Zm330 440q13 " +
            "0 21.5-8.5T840-310q0-13-8.5-21.5T810-340q-13 0-21.5 8.5T780-310q0 13 8.5 21.5T810-280ZM720-80H24" +
            "0q-50 0-85-35t-35-85v-80h240v-240q0-33 23.5-56.5T440-600h80q33 0 56.5 23.5T600-520v240h104q-2-8-" +
            "3-15t-1-15q0-46 32-78t78-32q46 0 78 32t32 78q0 38-22.5 67T840-204v4q0 50-35 85t-85 35Zm-240-80Zm" +
            "-40-120h80-80Zm40-484Z",
        "warning" to "m40-120 440-760 440 760H40Zm138-80h604L480-720 178-200Zm302-40q17 0 28.5-11.5T520-280q0-17-11.5-" +
            "28.5T480-320q-17 0-28.5 11.5T440-280q0 17 11.5 28.5T480-240Zm-40-120h80v-200h-80v200Zm40-100Z",
        "memory" to "M360-360v-240h240v240H360Zm80-80h80v-80h-80v80Zm-80 320v-80h-80q-33 0-56.5-23.5T200-280v-80h-80v" +
            "-80h80v-80h-80v-80h80v-80q0-33 23.5-56.5T280-760h80v-80h80v80h80v-80h80v80h80q33 0 56.5 23.5T760" +
            "-680v80h80v80h-80v80h80v80h-80v80q0 33-23.5 56.5T680-200h-80v80h-80v-80h-80v80h-80Zm320-160v-400" +
            "H280v400h400ZM480-480Z",
        "storage" to "M160-280h640v-240H160v240Zm520-60q25 0 42.5-17.5T740-400q0-25-17.5-42.5T680-460q-25 0-42.5 17.5T" +
            "620-400q0 25 17.5 42.5T680-340Zm200-260H767l-80-80H273l-80 80H80l137-137q11-11 25.5-17t30.5-6h41" +
            "4q16 0 30.5 6t25.5 17l137 137ZM160-200q-33 0-56.5-23.5T80-280v-320h800v320q0 33-23.5 56.5T800-20" +
            "0H160Z",
        "backup" to "M260-160q-91 0-155.5-63T40-377q0-78 47-139t123-78q25-92 100-149t170-57q117 0 198.5 81.5T760-520q" +
            "69 8 114.5 59.5T920-340q0 75-52.5 127.5T740-160H520q-33 0-56.5-23.5T440-240v-206l-64 62-56-56 16" +
            "0-160 160 160-56 56-64-62v206h220q42 0 71-29t29-71q0-42-29-71t-71-29h-60v-80q0-83-58.5-141.5T480" +
            "-720q-83 0-141.5 58.5T280-520h-20q-58 0-99 41t-41 99q0 58 41 99t99 41h100v80H260Zm220-280Z",
        "dinner" to "M280-80v-366q-51-14-85.5-56T160-600v-280h80v280h40v-280h80v280h40v-280h80v280q0 56-34.5 98T360-4" +
            "46v366h-80Zm400 0v-320H560v-280q0-83 58.5-141.5T760-880v800h-80Z",
        "oven" to "M200-120q-33 0-56.5-23.5T120-200v-560q0-33 23.5-56.5T200-840h560q33 0 56.5 23.5T840-760v560q0 33" +
            "-23.5 56.5T760-120H200Zm0-360v280h560v-280h-80v200H280v-200h-80Zm160 120h240v-120H360v120ZM200-5" +
            "60h560v-200H200v200Zm120-80q-17 0-28.5-11.5T280-680q0-17 11.5-28.5T320-720q17 0 28.5 11.5T360-68" +
            "0q0 17-11.5 28.5T320-640Zm160 0q-17 0-28.5-11.5T440-680q0-17 11.5-28.5T480-720q17 0 28.5 11.5T52" +
            "0-680q0 17-11.5 28.5T480-640Zm160 0q-17 0-28.5-11.5T600-680q0-17 11.5-28.5T640-720q17 0 28.5 11." +
            "5T680-680q0 17-11.5 28.5T640-640Z",
        "shower" to "M320-240q-17 0-28.5-11.5T280-280q0-17 11.5-28.5T320-320q17 0 28.5 11.5T360-280q0 17-11.5 28.5T32" +
            "0-240Zm160 0q-17 0-28.5-11.5T440-280q0-17 11.5-28.5T480-320q17 0 28.5 11.5T520-280q0 17-11.5 28." +
            "5T480-240Zm160 0q-17 0-28.5-11.5T600-280q0-17 11.5-28.5T640-320q17 0 28.5 11.5T680-280q0 17-11.5" +
            " 28.5T640-240ZM200-400v-80q0-106 68-184t172-92v-84h80v84q104 14 172 92t68 184v80H200Zm80-80h400q" +
            "0-83-58.5-141.5T480-680q-83 0-141.5 58.5T280-480Zm40 360q-17 0-28.5-11.5T280-160q0-17 11.5-28.5T" +
            "320-200q17 0 28.5 11.5T360-160q0 17-11.5 28.5T320-120Zm160 0q-17 0-28.5-11.5T440-160q0-17 11.5-2" +
            "8.5T480-200q17 0 28.5 11.5T520-160q0 17-11.5 28.5T480-120Zm160 0q-17 0-28.5-11.5T600-160q0-17 11" +
            ".5-28.5T640-200q17 0 28.5 11.5T680-160q0 17-11.5 28.5T640-120ZM480-480Z",
        "plant" to "M342-160h276l40-160H302l40 160Zm0 80q-28 0-49-17t-28-44l-45-179h520l-45 179q-7 27-28 44t-49 17H3" +
            "42ZM200-400h560v-80H200v80Zm280-240q0-100 70-170t170-70q0 90-57 156t-143 80v84h320v160q0 33-23.5" +
            " 56.5T760-320H200q-33 0-56.5-23.5T120-400v-160h320v-84q-86-14-143-80t-57-156q100 0 170 70t70 170" +
            "Z",
        "tune" to "M440-120v-240h80v80h320v80H520v80h-80Zm-320-80v-80h240v80H120Zm160-160v-80H120v-80h160v-80h80v24" +
            "0h-80Zm160-80v-80h400v80H440Zm160-160v-240h80v80h160v80H680v80h-80Zm-480-80v-80h400v80H120Z",
        "remote" to "M320-40q-33 0-56.5-23.5T240-120v-720q0-33 23.5-56.5T320-920h320q33 0 56.5 23.5T720-840v720q0 33-" +
            "23.5 56.5T640-40H320Zm0-80h320v-720H320v720Zm160-440q50 0 85-35t35-85q0-50-35-85t-85-35q-50 0-85" +
            " 35t-35 85q0 50 35 85t85 35Zm0-80q-17 0-28.5-11.5T440-680q0-17 11.5-28.5T480-720q17 0 28.5 11.5T" +
            "520-680q0 17-11.5 28.5T480-640Zm-80 240q17 0 28.5-11.5T440-440q0-17-11.5-28.5T400-480q-17 0-28.5" +
            " 11.5T360-440q0 17 11.5 28.5T400-400Zm160 0q17 0 28.5-11.5T600-440q0-17-11.5-28.5T560-480q-17 0-" +
            "28.5 11.5T520-440q0 17 11.5 28.5T560-400ZM400-280q17 0 28.5-11.5T440-320q0-17-11.5-28.5T400-360q" +
            "-17 0-28.5 11.5T360-320q0 17 11.5 28.5T400-280Zm160 0q17 0 28.5-11.5T600-320q0-17-11.5-28.5T560-" +
            "360q-17 0-28.5 11.5T520-320q0 17 11.5 28.5T560-280ZM400-160q17 0 28.5-11.5T440-200q0-17-11.5-28." +
            "5T400-240q-17 0-28.5 11.5T360-200q0 17 11.5 28.5T400-160Zm160 0q17 0 28.5-11.5T600-200q0-17-11.5" +
            "-28.5T560-240q-17 0-28.5 11.5T520-200q0 17 11.5 28.5T560-160Zm-240 40v-720 720Z",
        "up" to "M480-528 296-344l-56-56 240-240 240 240-56 56-184-184Z",
        "down" to "M480-344 240-584l56-56 184 184 184-184 56 56-240 240Z",
        "left" to "M560-240 320-480l240-240 56 56-184 184 184 184-56 56Z",
        "right" to "M504-480 320-664l56-56 240 240-240 240-56-56 184-184Z",
        "back" to "m313-440 224 224-57 56-320-320 320-320 57 56-224 224h487v80H313Z",
        "ok" to "M480-280q83 0 141.5-58.5T680-480q0-83-58.5-141.5T480-680q-83 0-141.5 58.5T280-480q0 83 58.5 141." +
            "5T480-280Zm0 200q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-8" +
            "5.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T4" +
            "80-80Zm0-80q134 0 227-93t93-227q0-134-93-227t-227-93q-134 0-227 93t-93 227q0 134 93 227t227 93Zm" +
            "0-320Z",
        "apps" to "M240-160q-33 0-56.5-23.5T160-240q0-33 23.5-56.5T240-320q33 0 56.5 23.5T320-240q0 33-23.5 56.5T24" +
            "0-160Zm240 0q-33 0-56.5-23.5T400-240q0-33 23.5-56.5T480-320q33 0 56.5 23.5T560-240q0 33-23.5 56." +
            "5T480-160Zm240 0q-33 0-56.5-23.5T640-240q0-33 23.5-56.5T720-320q33 0 56.5 23.5T800-240q0 33-23.5" +
            " 56.5T720-160ZM240-400q-33 0-56.5-23.5T160-480q0-33 23.5-56.5T240-560q33 0 56.5 23.5T320-480q0 3" +
            "3-23.5 56.5T240-400Zm240 0q-33 0-56.5-23.5T400-480q0-33 23.5-56.5T480-560q33 0 56.5 23.5T560-480" +
            "q0 33-23.5 56.5T480-400Zm240 0q-33 0-56.5-23.5T640-480q0-33 23.5-56.5T720-560q33 0 56.5 23.5T800" +
            "-480q0 33-23.5 56.5T720-400ZM240-640q-33 0-56.5-23.5T160-720q0-33 23.5-56.5T240-800q33 0 56.5 23" +
            ".5T320-720q0 33-23.5 56.5T240-640Zm240 0q-33 0-56.5-23.5T400-720q0-33 23.5-56.5T480-800q33 0 56." +
            "5 23.5T560-720q0 33-23.5 56.5T480-640Zm240 0q-33 0-56.5-23.5T640-720q0-33 23.5-56.5T720-800q33 0" +
            " 56.5 23.5T800-720q0 33-23.5 56.5T720-640Z",
        "source" to "M160-160q-33 0-56.5-23.5T80-240v-120h80v120h640v-480H160v120H80v-120q0-33 23.5-56.5T160-800h640q" +
            "33 0 56.5 23.5T880-720v480q0 33-23.5 56.5T800-160H160Zm300-140-56-58 83-82H80v-80h407l-83-82 56-" +
            "58 180 180-180 180Z",
    )

    /** Each icon as a variable, so that a rule can swap one for another, and as a class that draws it. */
    private val ICON_CSS = ":root {\n" + ICONS.entries.joinToString("\n") { (name, path) ->
        "  --icon-$name: url(\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 -960 960 960'%3E" +
            "%3Cpath d='$path'/%3E%3C/svg%3E\");"
    } + "\n}\n\n" + ICONS.keys.filterNot { it.endsWith("-on") }.joinToString("\n") { ".icon-$it { --icon: var(--icon-$it); }" }

    /** Home Assistant's weather conditions and the icon each shows. */
    private val WEATHER = mapOf(
        "clear-night" to "clear-night", "cloudy" to "cloudy", "exceptional" to "warning", "fog" to "fog", "hail" to "snowy",
        "lightning" to "lightning", "lightning-rainy" to "lightning", "partlycloudy" to "partly-cloudy", "pouring" to "rainy",
        "rainy" to "rainy", "snowy" to "snowy", "snowy-rainy" to "snowy", "sunny" to "sunny", "windy" to "cloudy",
        "windy-variant" to "cloudy",
    )

    private fun weatherIcons() = WEATHER.entries.joinToString("\n\n        ") { (state, icon) ->
        "[data-state=\"$state\"] .icon-weather,\n        .icon-weather[data-condition=\"$state\"] {\n          --icon: var(--icon-$icon);\n        }"
    }

    val STYLESHEET = """
        /*
         * Home style: flat tiles, cards and sheets in quiet tones, for day and night. Surfaces stand out by their tone,
         * and in daylight by a faint shadow; nothing has a border. Copy any block below into a module of your own:
         * the classes are the same everywhere.
         */
        :root {
          --page: #fbfaf8;
          --tile: #f1efeb;
          --control: #e4e1db;
          --ink: #24221f;
          --ink-muted: #5f5a53;
          --ink-faint: #8a847b;
          --blue: #dfe5ea;
          --on-blue: #1f2a33;
          --yellow: #f6f0de;
          --yellow-fill: #ece0b5;
          --peach: #f4e3dc;
          --peach-fill: #e8cabd;
          --blue-fill: #c3ced8;
          --accent: #0b57d0;
          --sheet: #fdfcfa;
          --dock: #f1efeb;
          --bar: #f1efeb;
          --scrim: rgb(0 0 0 / 0.32);
          --shadow: 0 1px 2px rgb(36 34 31 / 0.06), 0 1px 4px rgb(36 34 31 / 0.04);
          --dock-shadow: 0 -1px 6px rgb(36 34 31 / 0.05);
          --radius: 22px;
          --gap: 12px;
          --edge: 16px;
          font: 16px/1.45 var(--balm-font, system-ui), sans-serif;
          color: var(--ink);
          background: var(--page);
          scroll-behavior: smooth;
        }

        @media (prefers-color-scheme: dark) {
          :root {
            --page: #1a1918;
            --tile: #252422;
            --control: #34322e;
            --ink: #e4dfd8;
            --ink-muted: #9c968d;
            --ink-faint: #78736b;
            --blue: #343c42;
            --on-blue: #d5dde3;
            --yellow: #2c2a26;
            --yellow-fill: #4a4538;
            --peach: #4a3a36;
            --peach-fill: #5f4943;
            --blue-fill: #46525b;
            --accent: #a8c7fa;
            --sheet: #22211f;
            --dock: #201f1d;
            --bar: #201f1d;
            --scrim: rgb(0 0 0 / 0.5);
            --shadow: none;
            --dock-shadow: none;
          }
        }

        body {
          background: var(--page);
        }

        /* Behind the phone's own buttons at the bottom, where it has them, a bar in a tone of its own. */
        body::after {
          content: "";
          position: fixed;
          inset: auto 0 0 0;
          z-index: 20;
          height: var(--balm-bar-bottom, 0px);
          background: var(--bar);
          pointer-events: none;
        }

        /* Two columns on a phone, more where there is room; headings, cards and modules of your own span the row. */
        .board {
          grid-template-columns: repeat(2, minmax(0, 1fr));
          gap: var(--gap);
          padding: 8px var(--edge) 0;
        }

        /* The way into the app's settings closes the page, as quiet as a chip; a menu bar keeps it clear. */
        .balm-end button {
          background: var(--tile);
          color: var(--ink-muted);
        }

        .balm-end button:active {
          background: var(--control);
        }

        .board:has(.dock) ~ .balm-end {
          padding-bottom: 120px;
        }

        .board > .module {
          grid-column: 1 / -1;
          min-width: 0;
        }

        /* Tiles in a row are as tall as the tallest of them. */
        .board > .module:has(> .tile) {
          grid-column: auto;
          align-self: stretch;
          display: grid;
        }

        .board > .module:has(> .dock) {
          display: contents;
        }

        .board > .module:empty {
          display: none;
        }

        @media (min-width: 600px) {
          :root {
            --edge: 24px;
          }

          .board {
            grid-template-columns: repeat(4, minmax(0, 1fr));
          }

          .board > .module:has(> .card) {
            grid-column: span 2;
          }
        }

        @media (min-width: 1000px) {
          .board {
            grid-template-columns: repeat(6, minmax(0, 1fr));
            max-width: 1320px;
            margin: 0 auto;
          }
        }

        /* A module that uses none of these blocks still becomes a card. */
        .board > .module:not(:has(> .tile, > .card, > .section-title, > .home-header, > .chips, > .dock)) {
          padding: 20px;
          border-radius: var(--radius);
          background: var(--tile);
          box-shadow: var(--shadow);
        }

        h1, h2, p, figure {
          margin: 0;
        }

        button {
          font: inherit;
          color: inherit;
          border: 0;
          background: none;
          padding: 0;
          cursor: pointer;
        }

        /* Icons: always square, drawn in the color of their text, never on a background of their own */

        .icon {
          display: inline-block;
          flex: none;
          width: 24px;
          height: 24px;
          background: currentColor;
          -webkit-mask: var(--icon) center / contain no-repeat;
          mask: var(--icon) center / contain no-repeat;
        }

        /* ICONS */

        [data-state="on"] > .icon-lightbulb {
          --icon: var(--icon-lightbulb-on);
        }

        [data-state="on"] > .icon-power {
          --icon: var(--icon-power-on);
        }

        [data-state="on"] > .icon-toggle {
          --icon: var(--icon-toggle-on);
        }

        [data-state="on"] > .icon-fan {
          --icon: var(--icon-fan-on);
        }

        /* Text */

        .name {
          display: block;
          font-size: 15px;
          font-weight: 500;
          line-height: 20px;
        }

        .status {
          display: block;
          font-size: 13px;
          line-height: 18px;
          color: var(--ink-muted);
        }

        .status[data-off]::after {
          content: attr(data-off);
        }

        [data-state="on"] > .status[data-on]::after,
        [data-state="on"] > .text > .status[data-on]::after {
          content: attr(data-on);
        }

        [data-state="unavailable"] > .text > .status[data-unavailable]::after {
          content: attr(data-unavailable);
        }

        /* Headings */

        .home-header {
          padding: 24px 0 8px;
          text-align: center;
        }

        .home-header h1 {
          font-size: 28px;
          font-weight: 400;
          line-height: 36px;
        }

        .home-header p {
          margin-top: 4px;
          font-size: 14px;
          color: var(--ink-muted);
        }

        .section-title {
          padding: 20px 4px 0;
          font-size: 16px;
          font-weight: 500;
          line-height: 24px;
          scroll-margin-top: calc(var(--balm-inset-top, 0px) + 16px);
        }

        /* Chips: a row of areas, each opening its sheet */

        .chips {
          display: flex;
          gap: 10px;
          margin: 0 calc(var(--edge) * -1);
          padding: 4px var(--edge) 8px;
          overflow-x: auto;
          overscroll-behavior-x: contain;
          scrollbar-width: none;
        }

        .chips::-webkit-scrollbar {
          display: none;
        }

        .chip {
          flex: none;
          display: flex;
          align-items: center;
          gap: 12px;
          min-width: 148px;
          min-height: 64px;
          padding: 10px 20px 10px 16px;
          border-radius: 20px;
          background: var(--tile);
          box-shadow: var(--shadow);
          text-align: left;
          transition: scale 150ms ease-out;
        }

        a.chip {
          color: var(--ink);
          text-decoration: none;
        }

        .chip.lighting {
          background: var(--yellow);
        }

        .chip.climate {
          background: var(--peach);
        }

        .chip.cameras {
          background: var(--blue);
        }

        /* The chip of the view in sight: its own tone, filled stronger. */
        .chip[aria-current="true"] {
          background: var(--control);
        }

        .chip.lighting[aria-current="true"] {
          background: var(--yellow-fill);
        }

        .chip.climate[aria-current="true"] {
          background: var(--peach-fill);
        }

        .chip.cameras[aria-current="true"] {
          background: var(--blue-fill);
        }

        .chip .text {
          display: grid;
        }

        /*
         * Views, as the dashboards of a home app: favorites, all devices, lighting, climate. A module whose first
         * element names views in data-view shows in those only; chips with data-view-link choose one, and a swipe
         * across the page moves to the view beside.
         */
        html[data-view] .board {
          touch-action: pan-y;
        }

        .board.view-enter > .module:not([hidden]) {
          animation: view-enter 260ms cubic-bezier(0.2, 0, 0, 1);
        }

        @keyframes view-enter {
          from {
            opacity: 0;
            translate: var(--view-from, 0) 0;
          }
        }

        .chip .name {
          font-size: 14px;
        }

        .chip .status {
          font-size: 12px;
          line-height: 16px;
        }

        /* Tiles: tap to switch, drag across a light to dim it, hold it for its sheet */

        .tile {
          position: relative;
          isolation: isolate;
          display: flex;
          align-items: center;
          gap: 16px;
          width: 100%;
          min-height: 84px;
          padding: 12px 16px;
          border-radius: var(--radius);
          background: var(--tile);
          color: var(--ink);
          box-shadow: var(--shadow);
          overflow: hidden;
          text-align: left;
          -webkit-user-select: none;
          user-select: none;
          -webkit-touch-callout: none;
          touch-action: pan-y;
          transition: background-color 200ms ease-out, scale 150ms ease-out;
        }

        .tile:has(> .toggle) {
          padding: 0;
        }

        .tile > .toggle {
          position: relative;
          z-index: 1;
          display: flex;
          align-items: center;
          gap: 16px;
          flex: 1;
          align-self: stretch;
          min-width: 0;
          padding: 12px 16px;
          text-align: left;
        }

        .tile .text {
          display: grid;
          gap: 2px;
          min-width: 0;
        }

        .tile .name {
          display: -webkit-box;
          -webkit-box-orient: vertical;
          -webkit-line-clamp: 2;
          overflow: hidden;
        }

        .tile .status {
          white-space: nowrap;
          overflow: hidden;
          text-overflow: ellipsis;
        }

        .tile[data-state="on"] {
          background: var(--blue);
        }

        .tile[data-state="on"] .icon {
          color: var(--on-blue);
        }

        .tile.light[data-state="on"] {
          background: var(--yellow);
        }

        .tile.light[data-state="on"] .icon {
          color: var(--ink);
        }

        .tile.climate:not([data-state="off"], [data-state="unavailable"], [data-state="missing"]) {
          background: var(--peach);
        }

        .tile.climate[data-state="cool"] {
          background: var(--blue);
        }

        .tile.started {
          background: var(--blue);
        }

        /* A device with more states than on and off, such as a television or a vacuum, is on while not off. */
        .tile.device:not([data-state="off"], [data-state="standby"], [data-state="docked"], [data-state="idle"],
          [data-state="unavailable"], [data-state="missing"]) {
          background: var(--blue);
        }

        .tile.device:not([data-state="off"], [data-state="standby"], [data-state="docked"], [data-state="idle"],
          [data-state="unavailable"], [data-state="missing"]) .icon {
          color: var(--on-blue);
        }

        .tile.device:not([data-state="off"], [data-state="standby"]) > .text > .status[data-on]::after {
          content: attr(data-on);
        }

        /* An open window or door, a vacuum in trouble: a warm tone that asks for a look. */
        .tile.alert[data-state="on"],
        .tile.device[data-state="error"] {
          background: var(--peach);
        }

        .tile.alert[data-state="on"] .icon,
        .tile.device[data-state="error"] .icon {
          color: var(--ink);
        }

        /* A light that cannot dim shows no fill. */
        .tile.plain > .fill {
          display: none;
        }

        :is(button.tile, .chip, .tile:has(> .toggle)):active:not(.dragging) {
          scale: 0.97;
        }

        .tile.held {
          scale: 0.95;
        }

        /* The brightness of a light, filled from the left; a drag shows the finger's level until Home Assistant has it */

        .fill {
          position: absolute;
          inset: 0 auto 0 0;
          z-index: 0;
          width: calc(var(--level, 0) / var(--max, 255) * 100%);
          background: var(--yellow-fill);
          transition: width 240ms ease-out, height 240ms ease-out;
        }

        :not([data-state="on"]) > .fill {
          width: 0;
        }

        .dragging > .fill {
          width: var(--live);
          transition: none;
        }

        /* The slider that a drag sets: out of sight, but there for a screen reader */

        .level {
          position: absolute;
          left: 0;
          bottom: 0;
          width: 1px;
          height: 1px;
          margin: 0;
          opacity: 0;
          pointer-events: none;
        }

        /* Cards */

        .card {
          position: relative;
          overflow: hidden;
          border-radius: var(--radius);
          background: var(--tile);
          box-shadow: var(--shadow);
        }

        /* Media card */

        .media {
          display: grid;
          grid-template-columns: minmax(0, 1fr);
          gap: 12px;
          padding: 16px 16px 8px;
        }

        .media .now {
          display: flex;
          align-items: center;
          gap: 16px;
        }

        .media .art {
          position: relative;
          display: grid;
          place-items: center;
          flex: none;
          width: 56px;
          height: 56px;
          border-radius: 14px;
          overflow: hidden;
          color: var(--ink-muted);
        }

        .media .art img {
          position: absolute;
          inset: 0;
          width: 100%;
          height: 100%;
          object-fit: cover;
        }

        .media .art img[src=""] {
          display: none;
        }

        .media .text {
          flex: 1;
          min-width: 0;
        }

        .media .text > * {
          white-space: nowrap;
          overflow: hidden;
          text-overflow: ellipsis;
        }

        .media .idle,
        .media:is([data-state="playing"], [data-state="paused"]) .text > :not(.idle) {
          display: block;
        }

        .media .text > :not(.idle),
        .media:is([data-state="playing"], [data-state="paused"]) .idle {
          display: none;
        }

        .play {
          display: grid;
          place-items: center;
          flex: none;
          width: 56px;
          height: 56px;
          border-radius: 50%;
          background: var(--control);
          color: var(--ink);
          transition: background-color 200ms ease-out, scale 150ms ease-out;
        }

        .play .icon-pause,
        .play[data-state="playing"] .icon-play {
          display: none;
        }

        .play[data-state="playing"] .icon-pause {
          display: inline-block;
        }

        .play[data-state="playing"] {
          background: var(--blue);
          color: var(--on-blue);
        }

        .timeline {
          display: flex;
          align-items: center;
          gap: 8px;
        }

        .skip {
          display: grid;
          place-items: center;
          flex: none;
          width: 48px;
          height: 48px;
          border-radius: 50%;
          color: var(--ink-muted);
          transition: scale 150ms ease-out;
        }

        .play:active,
        .skip:active {
          scale: 0.92;
        }

        .track {
          position: relative;
          flex: 1;
          height: 4px;
          border-radius: 2px;
          background: var(--control);
          overflow: hidden;
        }

        .progress {
          position: absolute;
          inset: 0 auto 0 0;
          width: 0;
          background: var(--accent);
        }

        .volume {
          display: flex;
          align-items: center;
          gap: 16px;
          min-height: 48px;
          padding: 0 12px;
          color: var(--ink-muted);
        }

        .volume input[type="range"] {
          flex: 1;
          min-width: 0;
          height: 32px;
          margin: 0;
          accent-color: var(--accent);
        }

        /* Camera card */

        .camera {
          aspect-ratio: 16 / 9;
        }

        .camera img {
          display: block;
          width: 100%;
          height: 100%;
          object-fit: cover;
        }

        .camera img[src=""] {
          visibility: hidden;
        }

        .camera figcaption {
          position: absolute;
          inset: auto 0 0 0;
          display: flex;
          align-items: center;
          gap: 12px;
          padding: 40px 16px 14px;
          background: linear-gradient(transparent, rgb(0 0 0 / 0.55));
          color: #ffffff;
          font-size: 14px;
          font-weight: 500;
        }

        /* Sheets: popups from the bottom */

        .sheet {
          position: fixed;
          inset: auto 0 0 0;
          width: 100%;
          max-width: 640px;
          max-height: 88vh;
          margin: 0 auto;
          padding: 8px 24px calc(32px + var(--balm-inset-bottom, 0px));
          border: 0;
          border-radius: 28px 28px 0 0;
          background: var(--sheet);
          color: var(--ink);
          overflow: auto;
          overscroll-behavior: contain;
        }

        .sheet::before {
          content: "";
          display: block;
          width: 32px;
          height: 4px;
          margin: 8px auto 16px;
          border-radius: 2px;
          background: var(--ink-faint);
          opacity: 0.4;
        }

        .sheet:popover-open {
          animation: sheet-in 280ms cubic-bezier(0.2, 0, 0, 1);
        }

        .sheet::backdrop {
          background: var(--scrim);
        }

        @keyframes sheet-in {
          from {
            translate: 0 48px;
            opacity: 0;
          }
        }

        .sheet-header {
          display: flex;
          align-items: flex-start;
          gap: 16px;
          margin-bottom: 20px;
        }

        .sheet-header .text {
          flex: 1;
          min-width: 0;
          display: grid;
          gap: 2px;
          padding-top: 6px;
        }

        .sheet-header h2 {
          font-size: 22px;
          font-weight: 400;
          line-height: 28px;
        }

        .sheet-header .status {
          font-size: 14px;
          line-height: 20px;
        }

        .close {
          display: grid;
          place-items: center;
          flex: none;
          width: 48px;
          height: 48px;
          border-radius: 50%;
          background: var(--tile);
        }

        .sheet .grid {
          display: grid;
          grid-template-columns: repeat(2, minmax(0, 1fr));
          gap: var(--gap);
        }

        .sheet .card + .card {
          margin-top: var(--gap);
        }

        .sheet h3 {
          margin: 28px 4px 12px;
          font-size: 14px;
          font-weight: 500;
          color: var(--ink-muted);
        }

        .action {
          display: block;
          min-height: 48px;
          margin: 24px auto 0;
          padding: 0 28px;
          border-radius: 24px;
          background: var(--tile);
          font-size: 14px;
          font-weight: 500;
        }

        /* A light's sheet: a tall slider that fills from the bottom, and the whites and colors it can take */

        .pill {
          position: relative;
          isolation: isolate;
          width: 136px;
          height: min(320px, 44vh);
          margin: 12px auto 0;
          border-radius: 40px;
          background: var(--tile);
          overflow: hidden;
          touch-action: none;
          -webkit-user-select: none;
          user-select: none;
          transition: background-color 200ms ease-out;
        }

        .pill[data-state="on"] {
          background: var(--yellow);
        }

        .pill > .fill {
          inset: auto 0 0 0;
          width: auto;
          height: calc(var(--level, 0) / var(--max, 255) * 100%);
        }

        .pill:not([data-state="on"]) > .fill {
          height: 0;
        }

        .pill.dragging > .fill {
          width: auto;
          height: var(--live);
        }

        .pill > .toggle {
          position: absolute;
          inset: 0;
          z-index: 1;
          display: grid;
          place-content: center;
          justify-items: center;
          gap: 8px;
        }

        .pill .icon {
          width: 32px;
          height: 32px;
        }

        .pill .status {
          font-size: 20px;
          font-weight: 500;
          line-height: 28px;
          color: var(--ink);
        }

        .swatches {
          display: flex;
          flex-wrap: wrap;
          justify-content: center;
          gap: 16px;
          margin-top: 28px;
        }

        .swatches + .swatches {
          margin-top: 16px;
        }

        .swatch {
          width: 60px;
          height: 44px;
          border-radius: 14px;
          background: var(--swatch);
          box-shadow: var(--shadow);
          transition: scale 150ms ease-out;
        }

        .swatch:active {
          scale: 0.92;
        }

        /* A thermostat's sheet: its target, a step down and a step up, and its modes */

        .dial {
          display: flex;
          align-items: center;
          justify-content: center;
          gap: 28px;
          padding: 8px 0;
        }

        .step {
          display: grid;
          place-items: center;
          flex: none;
          width: 64px;
          height: 64px;
          border-radius: 50%;
          background: var(--tile);
          transition: scale 150ms ease-out;
        }

        .step:active {
          scale: 0.92;
        }

        .target {
          min-width: 128px;
          font-size: 56px;
          font-weight: 400;
          line-height: 64px;
          text-align: center;
          font-variant-numeric: tabular-nums;
        }

        .modes {
          display: flex;
          flex-wrap: wrap;
          justify-content: center;
          gap: 8px;
          margin-top: 28px;
        }

        .mode {
          min-height: 40px;
          padding: 0 18px;
          border-radius: 20px;
          background: var(--tile);
          font-size: 14px;
          font-weight: 500;
          transition: background-color 200ms ease-out;
        }

        .mode:is([data-mode="off"][data-state="off"], [data-mode="heat"][data-state="heat"],
          [data-mode="cool"][data-state="cool"], [data-mode="heat_cool"][data-state="heat_cool"],
          [data-mode="auto"][data-state="auto"], [data-mode="dry"][data-state="dry"],
          [data-mode="fan_only"][data-state="fan_only"]) {
          background: var(--blue);
          color: var(--on-blue);
        }

        /* Readings: one line each */

        .readings {
          display: grid;
          gap: 8px;
          margin: 0;
          padding: 0;
          list-style: none;
        }

        .readings li {
          display: flex;
          align-items: center;
          gap: 16px;
          min-height: 56px;
          padding: 0 18px;
          border-radius: 18px;
          background: var(--tile);
        }

        .readings .icon {
          color: var(--ink-muted);
        }

        .readings span {
          flex: 1;
          min-width: 0;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }

        .readings strong {
          font-weight: 500;
        }

        /* Menu bar at the bottom */

        .dock {
          position: fixed;
          inset: auto 0 0 0;
          z-index: 10;
          display: flex;
          justify-content: space-around;
          padding: 12px 8px calc(16px + var(--balm-inset-bottom, 0px));
          background: var(--dock);
          box-shadow: var(--dock-shadow);
        }

        .dock a {
          display: grid;
          justify-items: center;
          gap: 4px;
          min-width: 72px;
          color: var(--ink-muted);
          font-size: 12px;
          font-weight: 500;
          line-height: 16px;
          text-decoration: none;
        }

        .dock .indicator {
          display: grid;
          place-items: center;
          width: 64px;
          height: 32px;
          border-radius: 16px;
          transition: background-color 200ms ease-out;
        }

        .dock a[aria-current="true"] {
          color: var(--accent);
        }

        .dock a[aria-current="true"] .indicator {
          background: var(--blue);
          color: var(--on-blue);
        }

        .dock a[aria-current="true"] .icon-home {
          --icon: var(--icon-home-on);
        }

        /* A sheet's main actions: round buttons with a word under each */

        .actions {
          display: flex;
          justify-content: center;
          gap: 28px;
          margin: 8px 0 28px;
        }

        .actions button {
          display: grid;
          justify-items: center;
          gap: 8px;
          font-size: 13px;
          color: var(--ink-muted);
        }

        .actions .icon {
          box-sizing: content-box;
          padding: 20px;
          border-radius: 50%;
          background: var(--tile);
          color: var(--ink);
          transition: scale 150ms ease-out;
        }

        .actions button:active .icon {
          scale: 0.92;
        }

        .sheet .map {
          display: block;
          width: 100%;
          margin-top: 24px;
          border-radius: 18px;
          background: var(--tile);
        }

        /* Weather card: now, and the days ahead */

        .weather {
          display: grid;
          gap: 18px;
          padding: 18px 20px;
        }

        .weather .now {
          display: flex;
          align-items: center;
          gap: 16px;
        }

        .weather .now .icon {
          width: 40px;
          height: 40px;
        }

        .weather .degrees {
          font-size: 32px;
          font-weight: 400;
          line-height: 40px;
        }

        .forecast {
          display: grid;
          grid-template-columns: repeat(5, minmax(0, 1fr));
          gap: 8px;
          margin: 0;
          padding: 0;
          list-style: none;
          text-align: center;
          font-size: 13px;
          color: var(--ink-muted);
        }

        .forecast li {
          display: grid;
          justify-items: center;
          gap: 6px;
        }

        .forecast strong {
          font-weight: 500;
          color: var(--ink);
        }

        .icon-weather {
          --icon: var(--icon-partly-cloudy);
        }

        ${weatherIcons()}

        /* A helper with a few choices, such as a phase or a mode */

        .choice {
          display: grid;
          gap: 14px;
          padding: 18px 20px;
        }

        .choice-title {
          display: flex;
          align-items: center;
          gap: 16px;
        }

        .options {
          display: flex;
          flex-wrap: wrap;
          gap: 8px;
        }

        .options .mode {
          background: var(--page);
        }

        .mode[aria-pressed="true"] {
          background: var(--blue);
          color: var(--on-blue);
        }

        /* A remote's pad: round keys in a cross, and the keys beside it */

        .pad {
          display: grid;
          grid-template-columns: repeat(3, 64px);
          justify-content: center;
          gap: 12px;
          padding: 20px;
        }

        .pad .step:nth-child(1) {
          grid-column: 2;
        }

        .pad .step:nth-child(2) {
          grid-column: 1;
        }

        .pad .step:nth-child(5) {
          grid-column: 2;
        }

        /* People, small pills in a row */

        .people {
          display: flex;
          flex-wrap: wrap;
          justify-content: center;
          gap: 8px;
        }

        .person {
          display: inline-flex;
          align-items: center;
          gap: 8px;
          min-height: 36px;
          padding: 0 16px 0 12px;
          border-radius: 18px;
          background: var(--tile);
          font-size: 14px;
          font-weight: 500;
          transition: background-color 200ms ease-out;
        }

        .person .icon {
          width: 20px;
          height: 20px;
        }

        .person[data-state="home"] {
          background: var(--blue);
          color: var(--on-blue);
        }

        .person .status {
          font-size: 13px;
          color: inherit;
          opacity: 0.8;
        }

        @media (prefers-reduced-motion: reduce) {
          :root {
            scroll-behavior: auto;
          }

          .sheet:popover-open {
            animation: none;
          }

          .fill {
            transition: none;
          }

          .board.view-enter > .module:not([hidden]) {
            animation: none;
          }
        }
    """.trimIndent().replace("/* ICONS */", ICON_CSS)

    val SCRIPT = """
        // Home script: the parts of the Home style that move. Each function stands on its own.

        // A finger dragged across a light's tile, or up and down the slider in its sheet, sets its brightness as it
        // goes; Home Assistant hears of it a few times a second. Holding a tile opens its sheet once the finger lifts.
        // A plain tap stays a tap.
        function followFingers() {
          const HOLD = 420;
          const SLOP = 8;
          let gesture = null;

          const sheetOf = (surface) => {
            const id = surface.dataset.sheet;
            const module = surface.closest("[data-module]");
            return (module && module.querySelector("#" + CSS.escape(id))) || document.getElementById(id);
          };

          const open = (surface) => {
            const sheet = sheetOf(surface);
            if (!sheet || sheet.matches(".balm-popover-open")) return;
            if (!sheet.showPopover) return sheet.classList.add("balm-popover-open");
            if (!sheet.matches(":popover-open")) sheet.showPopover();
          };

          // The tap that ends a drag or a hold is not one.
          const swallowClick = () => {
            const swallow = (event) => {
              event.stopPropagation();
              event.preventDefault();
            };
            addEventListener("click", swallow, { capture: true, once: true });
            setTimeout(() => removeEventListener("click", swallow, { capture: true }), 400);
          };

          const arm = (held) => {
            if (gesture !== held || held.moving) return;
            held.armed = true;
            held.surface.classList.add("held");
          };

          addEventListener("pointerdown", (event) => {
            if (!event.isPrimary || event.button > 0) return;
            const surface = event.target.closest && event.target.closest("[data-drag], [data-sheet]");
            if (!surface) return;
            const held = {
              surface,
              input: surface.hasAttribute("data-drag") && !surface.classList.contains("plain") ? surface.querySelector("input[type=range]") : null,
              pointer: event.pointerId,
              x: event.clientX,
              y: event.clientY,
            };
            gesture = held;
            if (surface.dataset.sheet) held.timer = setTimeout(() => arm(held), HOLD);
          });

          addEventListener("contextmenu", (event) => {
            if (gesture && gesture.surface.contains(event.target)) {
              event.preventDefault();
              if (gesture.surface.dataset.sheet) arm(gesture);
            }
          });

          addEventListener("pointermove", (event) => {
            const held = gesture;
            if (!held || event.pointerId !== held.pointer || held.armed) return;
            const dx = event.clientX - held.x;
            const dy = event.clientY - held.y;
            const vertical = held.surface.dataset.drag === "y";
            if (!held.moving) {
              if (Math.hypot(dx, dy) < SLOP) return;
              clearTimeout(held.timer);
              if (!held.input || (vertical ? Math.abs(dy) < Math.abs(dx) : Math.abs(dx) < Math.abs(dy))) {
                gesture = null;
                return;
              }
              held.moving = true;
              held.from = Number(held.input.value);
              held.surface.setPointerCapture(event.pointerId);
              held.input.focus({ preventScroll: true });
              held.surface.classList.add("dragging");
            }
            const input = held.input;
            const box = held.surface.getBoundingClientRect();
            const min = Number(input.min);
            const max = Number(input.max);
            const step = Number(input.step) || 1;
            const moved = vertical ? -dy / box.height : dx / box.width;
            const value = Math.min(max, Math.max(min, Math.round((held.from + moved * (max - min)) / step) * step));
            const share = (value - min) / (max - min);
            held.surface.style.setProperty("--live", share * 100 + "%");
            const status = held.surface.querySelector("[data-brightness]");
            if (status && value > 0) status.dataset.on = percent(Math.max(0.01, share));
            if (String(value) !== input.value) {
              input.value = value;
              held.changed = true;
              input.dispatchEvent(new Event("input", { bubbles: true }));
            }
          });

          const finish = (event) => {
            const held = gesture;
            if (!held || event.pointerId !== held.pointer) return;
            gesture = null;
            clearTimeout(held.timer);
            held.surface.classList.remove("held");
            if (held.armed) {
              swallowClick();
              // After the lift, so that the lift does not close the sheet again.
              setTimeout(() => open(held.surface));
            } else if (held.moving) {
              if (held.changed) held.input.dispatchEvent(new Event("change", { bubbles: true }));
              held.input.blur();
              held.surface.classList.remove("dragging");
              swallowClick();
            }
          };
          addEventListener("pointerup", finish);
          addEventListener("pointercancel", finish);
        }

        // Lights say how bright they are while they are on.
        function showBrightness() {
          for (const status of document.querySelectorAll("[data-brightness]")) {
            const id = status.dataset.brightness;
            const on = status.dataset.on;
            const show = () => {
              if (status.closest(".dragging")) return;
              const brightness = ha.attr(id, "brightness");
              status.dataset.on = typeof brightness === "number" && brightness > 0 ? percent(Math.max(0.01, brightness / 255)) : on;
            };
            show();
            ha.on(id, show);
          }
        }

        // Readings in the numbers of the page's language, such as 21,5 °C in German.
        function showReadings() {
          for (const line of document.querySelectorAll("[data-reading]")) {
            const id = line.dataset.reading;
            const show = () => {
              const value = ha.state(id);
              if (value === undefined || value === "") return;
              if (/^\d{4}-\d{2}-\d{2}([ T]\d{2}:\d{2})?|^\d{2}:\d{2}(:\d{2})?$/.test(value)) {
                line.textContent = when(value);
                return;
              }
              if (Number.isNaN(Number(value))) return;
              const unit = ha.attr(id, "unit_of_measurement");
              // English writes 48%, German 48 %.
              const tight = unit === "%" && !/^de/.test(document.documentElement.lang);
              line.textContent = decimal(Number(value)) + (unit ? (tight ? "" : " ") + unit : "");
            };
            show();
            ha.on(id, show);
          }
        }

        // "2 on" on a chip or under a heading, or what it says when none is.
        function countOn() {
          for (const line of document.querySelectorAll("[data-count]")) {
            const ids = line.dataset.count.split(" ").filter(Boolean);
            const show = () => {
              const on = ids.filter((id) => ha.state(id) === "on").length;
              line.textContent = on ? (line.dataset.countText || "").replace("{n}", on) : line.dataset.countNone || "";
            };
            show();
            ha.on(ids, show);
          }
        }

        // A thermostat says its mode and the temperature in the room; its target moves at once with each step, and
        // Home Assistant hears of it once the steps stop.
        function showClimate() {
          for (const line of document.querySelectorAll("[data-climate]")) {
            const id = line.dataset.climate;
            const names = JSON.parse(line.dataset.modes || "{}");
            const show = () => {
              const now = ha.attr(id, "current_temperature");
              const parts = [names[ha.state(id)] || ""];
              if (typeof now === "number") parts.push(decimal(now) + "°");
              line.textContent = parts.filter(Boolean).join(" · ");
            };
            show();
            ha.on(id, show);
          }
          // Where the modes were not known when the card was made, they come from the thermostat itself.
          for (const box of document.querySelectorAll("[data-modes-of]")) {
            const id = box.dataset.modesOf;
            const names = JSON.parse(box.dataset.labels || "{}");
            let offered = "";
            const build = () => {
              const modes = ha.attr(id, "hvac_modes") || [];
              if (JSON.stringify(modes) !== offered) {
                offered = JSON.stringify(modes);
                box.replaceChildren(...modes.map((mode) => {
                  const button = document.createElement("button");
                  button.className = "mode";
                  button.textContent = names[mode] || mode;
                  button.dataset.entity = id;
                  button.dataset.action = "climate.set_hvac_mode";
                  button.dataset.params = JSON.stringify({ hvac_mode: mode });
                  button.dataset.modeOf = mode;
                  return button;
                }));
              }
              for (const button of box.children) button.setAttribute("aria-pressed", String(ha.state(id) === button.dataset.modeOf));
            };
            build();
            ha.on(id, build);
          }
          for (const button of document.querySelectorAll("[data-mode]")) {
            const id = button.dataset.entity;
            const show = () => button.setAttribute("aria-pressed", String(ha.state(id) === button.dataset.mode));
            show();
            ha.on(id, show);
          }
          for (const dial of document.querySelectorAll("[data-dial]")) {
            const id = dial.dataset.dial;
            const shown = dial.querySelector("[data-target]");
            let wanted = null;
            let timer = 0;
            const show = () => {
              const target = wanted === null ? ha.attr(id, "temperature") : wanted;
              shown.textContent = typeof target === "number" ? decimal(target) + "°" : "–";
            };
            for (const button of dial.querySelectorAll("[data-step]")) {
              button.addEventListener("click", () => {
                const from = wanted === null ? ha.attr(id, "temperature") : wanted;
                if (typeof from !== "number") return;
                const step = ha.attr(id, "target_temp_step") || 0.5;
                const low = ha.attr(id, "min_temp") ?? -Infinity;
                const high = ha.attr(id, "max_temp") ?? Infinity;
                wanted = Math.min(high, Math.max(low, Math.round((from + step * Number(button.dataset.step)) / step) * step));
                wanted = Number(wanted.toFixed(2));
                show();
                clearTimeout(timer);
                timer = setTimeout(() => {
                  const temperature = wanted;
                  ha.call("climate.set_temperature", { temperature }, { entity_id: id }).finally(() => {
                    if (wanted === temperature) wanted = null;
                    show();
                  });
                }, 700);
              });
            }
            show();
            ha.on(id, show);
          }
        }

        // A scene or script tile lights up for a moment when it starts.
        function confirmStarts() {
          document.addEventListener("click", (event) => {
            const tile = event.target.closest && event.target.closest(".tile.scene");
            if (!tile) return;
            tile.classList.add("started");
            clearTimeout(tile.startedTimer);
            tile.startedTimer = setTimeout(() => tile.classList.remove("started"), 1200);
          });
        }

        // The player's timeline moves on while it plays.
        function moveTimelines() {
          const bars = document.querySelectorAll("[data-progress]");
          if (!bars.length) return;
          const tick = () => {
            for (const bar of bars) {
              const player = ha.entity(bar.dataset.progress);
              const attributes = player ? player.attributes : {};
              const duration = attributes.media_duration;
              let position = attributes.media_position;
              if (typeof duration !== "number" || duration <= 0 || typeof position !== "number") {
                bar.style.width = "0";
                continue;
              }
              if (player.state === "playing" && attributes.media_position_updated_at) {
                position += (Date.now() - Date.parse(attributes.media_position_updated_at)) / 1000;
              }
              bar.style.width = Math.max(0, Math.min(1, position / duration)) * 100 + "%";
            }
          };
          tick();
          setInterval(tick, 1000);
        }

        // Camera pictures renew every ten seconds while the page is in view.
        function renewCameras() {
          const pictures = document.querySelectorAll("img[data-camera]");
          if (!pictures.length) return;
          setInterval(() => {
            if (document.hidden) return;
            for (const picture of pictures) {
              const source = ha.attr(picture.dataset.camera, "entity_picture");
              if (source) picture.src = source + (source.includes("?") ? "&" : "?") + "frame=" + Date.now();
            }
          }, 10000);
        }

        // Today's date under the page's title.
        function showToday() {
          const line = document.querySelector("[data-today]");
          if (!line) return;
          const options = { weekday: "long", day: "numeric", month: "long" };
          line.textContent = homeFormat("date", options).format(new Date());
        }

        // The menu bar scrolls to its section and marks the one in view.
        function followMenu() {
          const links = Array.from(document.querySelectorAll(".dock a[href^='#']"));
          if (!links.length) return;
          const target = (link) => document.getElementById(link.getAttribute("href").slice(1));
          const mark = (current) => links.forEach((link) => link.setAttribute("aria-current", String(link === current)));
          for (const link of links) {
            link.addEventListener("click", (event) => {
              const section = target(link);
              if (!section) return;
              event.preventDefault();
              if (link === links[0]) scrollTo({ top: 0 });
              else section.scrollIntoView({ block: "start" });
              mark(link);
            });
          }
          const pick = () => {
            let current = links[0];
            for (const link of links) {
              const section = target(link);
              if (section && section.getBoundingClientRect().top < innerHeight * 0.4) current = link;
            }
            if (innerHeight + scrollY >= document.documentElement.scrollHeight - 2) current = links[links.length - 1];
            mark(current);
          };
          let pending = false;
          addEventListener("scroll", () => {
            if (pending) return;
            pending = true;
            requestAnimationFrame(() => {
              pending = false;
              pick();
            });
          }, { passive: true });
          pick();
        }

        // Views: the module whose first element names views in data-view shows in those only. The chips that lead
        // to #name choose one, the back key returns to the first, and a swipe across the page moves to the one beside.
        function showViews() {
          const links = Array.from(document.querySelectorAll("[data-view-link]"));
          const names = [...new Set(links.map((link) => link.dataset.viewLink))];
          const board = document.querySelector("[data-balm-root]");
          if (!names.length || !board) return;
          const named = () => decodeURIComponent(location.hash.slice(1));
          const current = () => (names.includes(named()) ? named() : names[0]);
          let shown = null;
          const apply = () => {
            const name = current();
            const step = shown === null ? 0 : names.indexOf(name) - names.indexOf(shown);
            shown = name;
            document.documentElement.dataset.view = name;
            for (const section of board.querySelectorAll(":scope > [data-module]")) {
              const tagged = section.querySelector(":scope > [data-view]");
              const hide = Boolean(tagged) && !tagged.dataset.view.split(/\s+/).includes(name);
              if (section.hidden !== hide) section.hidden = hide;
            }
            for (const link of links) link.setAttribute("aria-current", String(link.dataset.viewLink === name));
            if (!step) return;
            board.style.setProperty("--view-from", step > 0 ? "40px" : "-40px");
            board.classList.remove("view-enter");
            void board.offsetWidth;
            board.classList.add("view-enter");
          };
          addEventListener("hashchange", () => {
            const before = shown;
            apply();
            if (shown !== before) scrollTo({ top: 0, behavior: "instant" });
          });
          board.addEventListener("animationend", (event) => {
            if (event.animationName === "view-enter") board.classList.remove("view-enter");
          });
          apply();

          let swipe = null;
          addEventListener("pointerdown", (event) => {
            const editing = document.documentElement.classList.contains("balm-editing");
            const own = event.target.closest && event.target.closest("[data-drag], .chips, input, select, textarea, [popover]");
            // Times of the touches themselves: a page that is busy for a moment does not make a quick swipe slow.
            swipe = !event.isPrimary || editing || own ? null : { x: event.clientX, y: event.clientY, time: event.timeStamp, pointer: event.pointerId };
          });
          addEventListener("pointercancel", () => {
            swipe = null;
          });
          addEventListener("pointerup", (event) => {
            const start = swipe;
            swipe = null;
            if (!start || event.pointerId !== start.pointer) return;
            const dx = event.clientX - start.x;
            const dy = event.clientY - start.y;
            if (event.timeStamp - start.time > 700 || Math.abs(dx) < 72 || Math.abs(dx) < Math.abs(dy) * 2) return;
            const next = names[names.indexOf(current()) + (dx < 0 ? 1 : -1)];
            if (next) location.hash = next === names[0] ? "" : next;
          });
        }

        // A state in words of the page's language: data-labels holds a word for each state, such as "docked".
        function showLabels() {
          for (const line of document.querySelectorAll("[data-label]")) {
            const id = line.dataset.label;
            const words = JSON.parse(line.dataset.labels || "{}");
            const show = () => {
              const state = ha.state(id);
              line.textContent = state === undefined ? "" : words[state] || state;
            };
            show();
            ha.on(id, show);
          }
        }

        // A timer counts down while it runs; idle, it says so.
        function showTimers() {
          const lines = Array.from(document.querySelectorAll("[data-timer]"));
          if (!lines.length) return;
          const clock = (seconds) => {
            const total = Math.max(0, Math.round(seconds));
            const hours = Math.floor(total / 3600);
            const rest = [Math.floor((total % 3600) / 60), total % 60].map((part) => String(part).padStart(2, "0")).join(":");
            return hours ? hours + ":" + rest : rest;
          };
          const span = (text) => (text || "0:00:00").split(":").reduce((sum, part) => sum * 60 + Number(part), 0);
          const tick = () => {
            for (const line of lines) {
              const id = line.dataset.timer;
              const state = ha.state(id);
              if (state === "active" && ha.attr(id, "finishes_at")) line.textContent = clock((Date.parse(ha.attr(id, "finishes_at")) - Date.now()) / 1000);
              else if (state === "paused") line.textContent = clock(span(ha.attr(id, "remaining")));
              else line.textContent = line.dataset.idle || "";
            }
          };
          tick();
          setInterval(tick, 1000);
        }

        // A date and time, such as an event's start: data-time names an entity and, after a space, its attribute.
        function showTimes() {
          for (const line of document.querySelectorAll("[data-time]")) {
            const [id, attribute] = line.dataset.time.split(" ");
            const show = () => {
              const value = attribute ? ha.attr(id, attribute) : ha.state(id);
              line.textContent = value ? when(String(value)) : line.dataset.none || "";
            };
            show();
            ha.on(id, show);
          }
        }

        // Lights tell what they can: one that cannot dim has no fill to drag, and whites and colors show where they work.
        function fitLights() {
          const fit = () => {
            for (const surface of document.querySelectorAll("[data-drag][data-entity^='light.']")) {
              const modes = ha.attr(surface.dataset.entity, "supported_color_modes");
              if (Array.isArray(modes)) surface.classList.toggle("plain", !modes.some((mode) => mode !== "onoff"));
            }
            for (const row of document.querySelectorAll("[data-needs][data-for]")) {
              const modes = ha.attr(row.dataset.for, "supported_color_modes");
              if (!Array.isArray(modes)) continue;
              const wanted = row.dataset.needs === "color" ? ["hs", "rgb", "rgbw", "rgbww", "xy"] : [row.dataset.needs];
              row.hidden = !modes.some((mode) => wanted.includes(mode));
            }
          };
          const ids = [...new Set(Array.from(document.querySelectorAll("[data-drag][data-entity^='light.'], [data-needs][data-for]"),
            (element) => element.dataset.entity || element.dataset.for))];
          fit();
          if (ids.length) ha.on(ids, fit);
        }

        // A helper's choices as buttons, made from what Home Assistant offers; the chosen one stands out. A player's
        // sources work the same: data-list names the attribute with the choices, data-choose the action, data-key its
        // field and data-current the attribute with the chosen one.
        function showChoices() {
          for (const box of document.querySelectorAll("[data-options]")) {
            const id = box.dataset.options;
            const service = box.dataset.choose || id.split(".")[0] + ".select_option";
            const key = box.dataset.key || "option";
            const chosen = () => (box.dataset.current ? ha.attr(id, box.dataset.current) : ha.state(id));
            let offered = "";
            const show = () => {
              const options = ha.attr(id, box.dataset.list || "options") || [];
              if (JSON.stringify(options) !== offered) {
                offered = JSON.stringify(options);
                // Nothing to choose from, such as a player that names no sources: the card says so.
                if (!options.length) {
                  const none = document.createElement("span");
                  none.className = "status";
                  none.textContent = box.dataset.none || "";
                  box.replaceChildren(none);
                  return;
                }
                box.replaceChildren(...options.map((option) => {
                  const button = document.createElement("button");
                  button.className = "mode";
                  button.textContent = option;
                  button.dataset.entity = id;
                  button.dataset.action = service;
                  button.dataset.params = JSON.stringify({ [key]: option });
                  button.dataset.option = option;
                  return button;
                }));
              }
              for (const button of box.children) button.setAttribute("aria-pressed", String(button.dataset.option === chosen()));
            };
            show();
            ha.on(id, show);
          }
        }

        // The days ahead, asked from Home Assistant now and then.
        function showForecasts() {
          for (const list of document.querySelectorAll("[data-forecast]")) {
            const id = list.dataset.forecast;
            const day = homeFormat("date", { weekday: "short" });
            const load = () => ha.call("weather.get_forecasts", { type: "daily" }, { entity_id: id }).then((answer) => {
              const days = ((answer && answer[id]) || {}).forecast || [];
              list.replaceChildren(...days.slice(0, 5).map((item) => {
                const entry = document.createElement("li");
                const icon = document.createElement("i");
                icon.className = "icon icon-weather";
                icon.dataset.condition = item.condition || "";
                const name = document.createElement("span");
                name.textContent = day.format(new Date(item.datetime));
                const high = document.createElement("strong");
                high.textContent = Math.round(item.temperature) + "°";
                const low = document.createElement("span");
                low.textContent = typeof item.templow === "number" ? Math.round(item.templow) + "°" : "";
                entry.append(name, icon, high, low);
                return entry;
              }));
            }, () => list.replaceChildren());
            load();
            setInterval(load, 30 * 60 * 1000);
          }
        }

        function when(value) {
          if (/^\d{2}:\d{2}/.test(value)) return value.slice(0, 5);
          const date = new Date(value.includes("T") || value.length <= 10 ? value : value.replace(" ", "T"));
          if (Number.isNaN(date.getTime())) return value;
          if (value.length <= 10) return homeFormat("date", { day: "numeric", month: "long" }).format(date);
          const today = new Date().toDateString() === date.toDateString();
          const options = today ? { hour: "2-digit", minute: "2-digit" } : { weekday: "short", hour: "2-digit", minute: "2-digit" };
          return homeFormat("date", options).format(date);
        }

        function percent(share) {
          return homeFormat("number", { style: "percent" }).format(share);
        }

        function decimal(value) {
          return homeFormat("number", { maximumFractionDigits: 1 }).format(value);
        }

        // A format in the page's language, made once: making one takes long, and a page shows many numbers at once.
        function homeFormat(kind, options) {
          const made = homeFormat.made || (homeFormat.made = new Map());
          const key = kind + JSON.stringify(options);
          if (!made.has(key)) {
            const lang = document.documentElement.lang || undefined;
            made.set(key, kind === "number" ? new Intl.NumberFormat(lang, options) : new Intl.DateTimeFormat(lang, options));
          }
          return made.get(key);
        }

        showViews();
        followFingers();
        fitLights();
        showBrightness();
        showLabels();
        showTimers();
        showTimes();
        showChoices();
        showForecasts();
        showReadings();
        countOn();
        showClimate();
        confirmStarts();
        moveTimelines();
        renewCameras();
        showToday();
        followMenu();
    """.trimIndent()
}
