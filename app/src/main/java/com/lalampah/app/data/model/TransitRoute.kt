package com.lalampah.app.data.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class StopRealtimeEta(
    val stopName: String,
    val etaTime: String,               // e.g. "08:28 WIB"
    val etaMinutesFromTerminal: Int,   // e.g. 8 menit dari keberangkatan terminal
    val trafficCondition: String = "Lancar" // "Lancar", "Ramai Lancar", "Padat Merayap"
)

data class BusFleetSchedule(
    val busCode: String,                   // Kode Bis, e.g. "TMB-01A", "TMB-01B" (Hanya kode bis yang muncul)
    val mainTerminalName: String,          // Terminal/Halte Besar Utama Keberangkatan, e.g. "Terminal Cicaheum"
    val terminalArrivalTime: String,       // Waktu Kedatangan Bis di Terminal, e.g. "08:00 WIB"
    val restDurationMinutes: Int = 20,     // Estimasi Istirahat 20 Menit dari semenjak kedatangan di terminal
    val terminalDepartureTime: String,     // Estimasi Keberangkatan dari Terminal = 08:20 WIB (+20 menit)
    val destinationTerminal: String,       // Terminal Tujuan Akhir, e.g. "Terminal Leuwipanjang"
    val etaDestinationTime: String,        // Estimasi Tiba di Terminal Tujuan Akhir, e.g. "09:05 WIB"
    val status: BusOperationalStatus = BusOperationalStatus.RESTING_MAIN_STOP,
    val intermediateStops: List<StopRealtimeEta> = emptyList(), // Estimasi kedatangan di halte menyesuaikan kondisi lapangan real-time
    val passengerCount: Int = 18,          // Jumlah Penumpang Terkini dalam Bus
    val maxCapacity: Int = 30              // Kapasitas Maksimal Bus (e.g. 30 Kursi)
)

enum class BusOperationalStatus(val label: String, val badgeColorHex: Long) {
    IN_TRANSIT("Menyalakan Pelacak (Berjalan)", 0xFF16A34A),
    RESTING_MAIN_STOP("Istirahat di Terminal (20 mnt)", 0xFFD97706),
    DEPARTING_SOON("Siap Berangkat", 0xFF0284C7),
    STANDBY_TERMINAL("Standby di Terminal", 0xFF64748B)
}

data class TransitRoute(
    val id: String,
    val code: String,              // e.g. "TMB-01", "TMP-04D"
    val name: String,              // e.g. "Cicaheum - Leuwipanjang"
    val type: TransitType,         // TMB, TEMAN_BUS, ANGKOT
    val fare: String,              // "Rp 4.000"
    val operationalHours: String,  // "05.30 - 19.00 WIB"
    val intervalMinutes: Int,      // 10
    val nextBusEtaMinutes: Int,    // 3
    val liveBusPlate: String,      // "D 7842 AB"
    val currentHalte: String,      // "Halte Alun-Alun Bandung"
    val stopsCount: Int,           // 24 Halte
    val colorHex: Long,
    val stops: List<String>,
    val mainTerminal: String = "Terminal Cicaheum", // Halte Besar / Terminal Utama keberangkatan
    val returnTerminal: String = "Terminal Leuwipanjang", // Terminal Tujuan sebaliknya
    val fleetSchedules: List<BusFleetSchedule> = emptyList()
)

enum class TransitType(val displayName: String) {
    ALL("Semua"),
    TMB("Trans Metro Bandung"),
    TEMAN_BUS("Teman Bus (TMP)"),
    ANGKOT("Angkot")
}

object TransitDummyData {
    fun createDynamicFleetSchedules(
        baseCode: String,
        originTerminal: String,
        destinationTerminal: String,
        stops: List<String>
    ): List<BusFleetSchedule> {
        val intermediateStops = if (stops.size > 2) stops.subList(1, stops.size - 1) else stops

        fun formatClock(offsetMinutes: Int): String {
            val cal = java.util.Calendar.getInstance()
            cal.add(java.util.Calendar.MINUTE, offsetMinutes)
            return String.format(
                java.util.Locale.getDefault(),
                "%02d:%02d WIB",
                cal.get(java.util.Calendar.HOUR_OF_DAY),
                cal.get(java.util.Calendar.MINUTE)
            )
        }

        // Konfigurasi 4 armada berjarak realistis dari jam aktual saat ini
        val fleetConfigs = listOf(
            Triple("B", BusOperationalStatus.IN_TRANSIT, -20),
            Triple("A", BusOperationalStatus.RESTING_MAIN_STOP, -8),
            Triple("C", BusOperationalStatus.DEPARTING_SOON, -18),
            Triple("D", BusOperationalStatus.STANDBY_TERMINAL, 10)
        )

        return fleetConfigs.mapIndexed { idx, (suffix, status, arrivalOffset) ->
            val busCode = when {
                baseCode.startsWith("TMP-") -> "$baseCode.${idx + 1}"
                baseCode.contains("-") -> "$baseCode$suffix"
                else -> "$baseCode-$suffix"
            }
            val departureOffset = arrivalOffset + 20
            val stopEtas = intermediateStops.mapIndexed { stopIdx, stopName ->
                val minutesFromDep = (stopIdx + 1) * 7 + 1
                val totalStopOffset = departureOffset + minutesFromDep
                val traffic = when ((stopIdx + idx) % 4) {
                    0 -> "Lancar"
                    1 -> "Ramai Lancar"
                    2 -> "Padat Merayap"
                    else -> "Lancar"
                }
                StopRealtimeEta(
                    stopName = stopName,
                    etaTime = formatClock(totalStopOffset),
                    etaMinutesFromTerminal = minutesFromDep,
                    trafficCondition = traffic
                )
            }
            val destOffset = departureOffset + (intermediateStops.size + 1) * 7 + 7
            BusFleetSchedule(
                busCode = busCode,
                mainTerminalName = originTerminal,
                terminalArrivalTime = formatClock(arrivalOffset),
                restDurationMinutes = 20,
                terminalDepartureTime = formatClock(departureOffset),
                destinationTerminal = destinationTerminal,
                etaDestinationTime = formatClock(destOffset),
                status = status,
                intermediateStops = stopEtas,
                passengerCount = 14 + (idx * 5) % 15,
                maxCapacity = 30
            )
        }
    }

    fun findRoute(codeOrId: String): TransitRoute {
        val cleanInput = try {
            java.net.URLDecoder.decode(codeOrId, "UTF-8")
        } catch (_: Exception) {
            codeOrId
        }.replace("+", " ").trim()
        val query = cleanInput
        val upperQuery = query.uppercase()

        // 0. Format Barcode Spesifik Armada Bus Dishub: LALAMPAH-BUS:{id}:{plate}:{route_code}:{origin}:{destination}:{fare}
        if (upperQuery.startsWith("LALAMPAH-BUS") || upperQuery.contains("LALAMPAH-BUS")) {
            val parts = query.split(":")
            val plate = parts.getOrNull(2)?.replace("+", " ")?.trim().orEmpty()
            val routeCode = parts.getOrNull(3)?.trim().orEmpty()
            val p4 = parts.getOrNull(4)?.replace("+", " ")?.trim().orEmpty()
            val p5 = parts.getOrNull(5)?.replace("+", " ")?.trim().orEmpty()
            val p6 = parts.getOrNull(6)?.replace("+", " ")?.trim().orEmpty()

            val isP4Numeric = p4.toLongOrNull() != null
            val rawOrigin = if (!isP4Numeric) p4 else ""
            val rawDest = if (!isP4Numeric) p5 else ""
            val fareStr = if (isP4Numeric) p4 else p6

            val isOriginValid = rawOrigin.isNotEmpty() && 
                !rawOrigin.equals("Asal", ignoreCase = true) && 
                !rawOrigin.equals("Halte Keberangkatan", ignoreCase = true) &&
                !rawOrigin.equals("Pemberangkatan Awal", ignoreCase = true)

            val isDestValid = rawDest.isNotEmpty() && 
                !rawDest.equals("Tujuan", ignoreCase = true) && 
                !rawDest.equals("Halte Tujuan", ignoreCase = true) &&
                !rawDest.equals("Terminus Akhir", ignoreCase = true)

            if (routeCode.isNotEmpty()) {
                val matched = routes.find {
                    it.code.equals(routeCode, ignoreCase = true) ||
                    it.code.replace("-", "").equals(routeCode.replace("-", ""), ignoreCase = true)
                }

                val finalOrigin = when {
                    isOriginValid -> rawOrigin
                    matched != null -> matched.mainTerminal
                    else -> "Terminal Keberangkatan"
                }

                val finalDest = when {
                    isDestValid -> rawDest
                    matched != null -> matched.returnTerminal
                    else -> "Terminal Tujuan"
                }

                val dynamicName = when {
                    isP4Numeric && p5.isNotEmpty() -> {
                        val inside = if (p5.contains("(") && p5.contains(")")) p5.substringAfter("(").substringBefore(")") else p5
                        inside.replace(Regex("^Koridor\\s+\\d+\\s*"), "").trim().replace("-", "⇄").replace("–", "⇄").ifBlank {
                            "${finalOrigin.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").trim()} ⇄ ${finalDest.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").trim()}"
                        }
                    }
                    else -> {
                        val oClean = finalOrigin.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").trim()
                        val dClean = finalDest.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").trim()
                        "$oClean ⇄ $dClean"
                    }
                }
                val dynamicFare = if (fareStr.isNotEmpty()) "Rp ${java.text.NumberFormat.getNumberInstance(java.util.Locale("id", "ID")).format(fareStr.toLongOrNull() ?: 5000L)}" else (matched?.fare ?: "Rp 5.000")

                if (matched != null) {
                    return prepareRouteSchedules(matched.copy(
                        name = dynamicName,
                        fare = dynamicFare,
                        liveBusPlate = if (plate.isNotEmpty()) plate else matched.liveBusPlate,
                        mainTerminal = finalOrigin,
                        returnTerminal = finalDest,
                        stops = listOf(finalOrigin, "Halte Alun-Alun Bandung", finalDest)
                    ))
                } else {
                    val dynamicType = when {
                        routeCode.startsWith("TMP") -> TransitType.TEMAN_BUS
                        routeCode.startsWith("AK") || routeCode.startsWith("ANGKOT") -> TransitType.ANGKOT
                        else -> TransitType.TMB
                    }
                    return TransitRoute(
                        id = routeCode.lowercase().replace("-", "_"),
                        code = routeCode,
                        name = dynamicName,
                        type = dynamicType,
                        fare = dynamicFare,
                        operationalHours = "05.30 - 19.00 WIB",
                        intervalMinutes = 10,
                        nextBusEtaMinutes = 3,
                        liveBusPlate = plate,
                        currentHalte = if (finalOrigin.isNotEmpty()) "Halte $finalOrigin" else "Halte Keberangkatan",
                        stopsCount = 20,
                        colorHex = if (routeCode.startsWith("TMP")) 0xFF0C4A9E else 0xFF1EA75A,
                        stops = listOf(finalOrigin.ifEmpty { "Keberangkatan" }, finalDest.ifEmpty { "Tujuan" }),
                        mainTerminal = if (finalOrigin.isNotEmpty()) finalOrigin else "Terminal $routeCode",
                        returnTerminal = if (finalDest.isNotEmpty()) finalDest else "Terminal Tujuan"
                    )
                }
            }
        }

        // 1. Cek kecocokan langsung Kode Rute persis atau substring (e.g. "TMB-01", "TMP-04D", "TMB-02", "TMP-02D", "AK-08", "DAMRI-01")
        val matchByCode = routes.find { r ->
            upperQuery == r.code.uppercase() ||
            upperQuery.contains(r.code.uppercase()) ||
            upperQuery.replace("-", "").contains(r.code.replace("-", "").uppercase()) ||
            upperQuery == r.id.uppercase()
        }
        if (matchByCode != null) {
            return prepareRouteSchedules(matchByCode)
        }

        // 2. Deteksi Pintar Berdasarkan Terminal / Trayek Populer di Kota Bandung
        // a. Cibiru / Elang (TMB-01 Koridor 1)
        if (upperQuery.contains("CIBIRU") || upperQuery.contains("ELANG")) {
            val r = routes.find { it.code.startsWith("TMB-01") || it.name.contains("Cibiru", ignoreCase = true) || it.name.contains("Elang", ignoreCase = true) }
            if (r != null) return prepareRouteSchedules(r)
        }

        // b. Cicaheum & Leuwipanjang (DAMRI / Trayek Antar Terminal)
        if (upperQuery.contains("CICAHEUM") && upperQuery.contains("LEUWI")) {
            val r = routes.find { it.code.startsWith("DAMRI") || (it.name.contains("Cicaheum", ignoreCase = true) && it.name.contains("Leuwi", ignoreCase = true)) }
            if (r != null) return prepareRouteSchedules(r)
        }

        // c. Leuwipanjang & Dago (TMP-04D)
        if (upperQuery.contains("DAGO")) {
            val r = routes.find { it.code.startsWith("TMP-04") || it.name.contains("Dago", ignoreCase = true) }
            if (r != null) return prepareRouteSchedules(r)
        }

        // d. Cicaheum & Cibeureum (TMB-02)
        if (upperQuery.contains("CIBEUREUM")) {
            val r = routes.find { it.code.startsWith("TMB-02") || it.name.contains("Cibeureum", ignoreCase = true) }
            if (r != null) return prepareRouteSchedules(r)
        }

        // e. Parahyangan / KBP / IKEA (TMP-02D)
        if (upperQuery.contains("PARAHYANGAN") || upperQuery.contains("KBP") || upperQuery.contains("IKEA")) {
            val r = routes.find { it.code.startsWith("TMP-02") || it.name.contains("Parahyangan", ignoreCase = true) }
            if (r != null) return prepareRouteSchedules(r)
        }

        // f. Ledeng / Setiabudi (AK-08)
        if (upperQuery.contains("LEDENG") || upperQuery.contains("SETIABUDI")) {
            val r = routes.find { it.code.startsWith("AK-08") || it.name.contains("Ledeng", ignoreCase = true) }
            if (r != null) return prepareRouteSchedules(r)
        }

        // g. Antapani / Stasiun Hall (TMB-05)
        if (upperQuery.contains("ANTAPANI") || upperQuery.contains("HALL")) {
            val r = routes.find { it.code.startsWith("TMB-05") || it.name.contains("Antapani", ignoreCase = true) }
            if (r != null) return prepareRouteSchedules(r)
        }

        // 3. Cek apakah query mengandung nama terminal awal / akhir rute
        val matchByTerminals = routes.find { r ->
            (upperQuery.contains(r.mainTerminal.uppercase()) || upperQuery.contains(r.returnTerminal.uppercase()))
        }
        if (matchByTerminals != null) {
            return prepareRouteSchedules(matchByTerminals)
        }

        // 4. Cek apakah query mengandung plat nomor bus armada (e.g. D 7842 AB, D 7109 BB)
        val matchByBusPlate = routes.find { r ->
            upperQuery.contains(r.liveBusPlate.replace(" ", "").uppercase()) ||
            r.fleetSchedules.any { upperQuery.contains(it.busCode.uppercase()) }
        }
        if (matchByBusPlate != null) {
            return prepareRouteSchedules(matchByBusPlate)
        }

        // 5. Cek kecocokan potongan nama rute
        val matchByNamePart = routes.find { r ->
            r.name.split(Regex("[-–—⇄>]")).any { part ->
                val p = part.trim()
                p.length >= 4 && upperQuery.contains(p.uppercase())
            }
        }
        if (matchByNamePart != null) {
            return prepareRouteSchedules(matchByNamePart)
        }

        return prepareRouteSchedules(routes.first())
    }

    private fun prepareRouteSchedules(r: TransitRoute): TransitRoute {
        val dynamicSchedules = createDynamicFleetSchedules(
            baseCode = r.code,
            originTerminal = r.mainTerminal,
            destinationTerminal = r.returnTerminal,
            stops = r.stops
        )
        return r.copy(fleetSchedules = dynamicSchedules)
    }

    /**
     * Resolusi Judul Rute Secara Presisi dari Konten QR yang Dipindai
     * Misalnya jika QR memuat "Cibiru - Leuwipanjang", riwayat akan menyimpan "TMB-01: Cibiru ⇄ Leuwipanjang"
     */
    fun resolveRouteTitleFromQr(qrContent: String, matchedRoute: TransitRoute): String {
        var str = qrContent
        repeat(2) {
            str = try {
                java.net.URLDecoder.decode(str, "UTF-8")
            } catch (_: Exception) {
                str
            }
            str = str.replace("+", " ")
        }
        val cleanQr = str.trim()
        val upper = cleanQr.uppercase()

        // Helper official terminal resolver
        fun getOfficialEndpoints(routeCode: String): Pair<String, String> {
            val u = routeCode.uppercase()
            return when {
                u.startsWith("TMB-01") -> "Cibiru" to "Elang"
                u.startsWith("TMB-02") -> "Cicaheum" to "Cibeureum"
                u.startsWith("TMP-04D") -> "Leuwipanjang" to "Dago Atas"
                u.startsWith("TMP-02D") -> "IKEA KBP" to "Alun-Alun Bandung"
                u.startsWith("TMB-05") -> "Antapani" to "Stasiun Hall Bandung"
                u.startsWith("DAMRI") -> "Cicaheum" to "Leuwipanjang"
                u.startsWith("AK") || u.startsWith("ANGKOT") -> "Ledeng" to "Stasiun Hall"
                else -> "Cibiru" to "Elang"
            }
        }

        // 0. Format Resmi Barcode Unit Bis: LALAMPAH-BUS:{id}:{plate}:{route_code}:{origin}:{destination}:{fare}
        if (upper.startsWith("LALAMPAH-BUS") || upper.contains("LALAMPAH-BUS")) {
            val parts = cleanQr.split(":")
            val plate = parts.getOrNull(2)?.replace("+", " ")?.trim().orEmpty()
            val code = parts.getOrNull(3)?.trim()?.ifBlank { matchedRoute.code } ?: matchedRoute.code
            val p4 = parts.getOrNull(4)?.replace("+", " ")?.trim().orEmpty()
            val p5 = parts.getOrNull(5)?.replace("+", " ")?.trim().orEmpty()

            val p4Digits = p4.replace(Regex("[^0-9]"), "")
            val isP4Numeric = p4Digits.isNotEmpty() && p4Digits.length in 3..6
            val isP5Numeric = p5.replace(Regex("[^0-9]"), "").isNotEmpty() && p5.replace(Regex("[^0-9]"), "").length in 3..6

            val isP4Invalid = isP4Numeric || p4.isEmpty() ||
                p4.contains("Asal", ignoreCase = true) ||
                p4.contains("Keberangkatan", ignoreCase = true) ||
                p4.contains("Pemberangkatan", ignoreCase = true) ||
                p4.contains("Koridor", ignoreCase = true)

            val isP5Invalid = isP5Numeric || p5.isEmpty() ||
                p5.contains("Tujuan", ignoreCase = true) ||
                p5.contains("Terminus", ignoreCase = true) ||
                p5.contains("Koridor", ignoreCase = true)

            val (offOrigin, offDest) = getOfficialEndpoints(code)

            val cleanOrigin = if (!isP4Invalid) {
                p4.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").trim()
            } else {
                matchedRoute.mainTerminal.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").ifBlank { offOrigin }
            }

            val cleanDest = if (!isP5Invalid) {
                p5.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").trim()
            } else {
                matchedRoute.returnTerminal.replace(Regex("^Terminal\\s+", RegexOption.IGNORE_CASE), "").ifBlank { offDest }
            }

            val routeName = if (isP4Numeric && p5.contains("(") && p5.contains(")")) {
                val inside = p5.substringAfter("(").substringBefore(")").replace("-", "⇄").replace("–", "⇄").trim()
                if (inside.contains("⇄")) inside else "$cleanOrigin ⇄ $cleanDest"
            } else {
                "$cleanOrigin ⇄ $cleanDest"
            }

            return if (plate.isNotEmpty()) "$code ($plate): $routeName" else "$code: $routeName"
        }

        // 1. Ekstraksi otomatis jika QR memuat format pasangan terminal "[Origin] - [Destination]"
        val matchPattern = Regex("([a-zA-Z\\s]{3,20})[-–—⇄>]+([a-zA-Z\\s]{3,20})")
        val matchResult = matchPattern.find(cleanQr)
        if (matchResult != null) {
            val rawOrigin = matchResult.groupValues[1].trim()
            val rawDest = matchResult.groupValues[2].trim()

            // Filter agar bukan teks kode seperti "TMB - 01" atau "QRIS - SHOPEEPAY"
            val ignoredKeywords = listOf("TMB", "TMP", "AK", "DAMRI", "QRIS", "BUS", "LALAMPAH", "SHOPEEPAY", "GOPAY", "DANA")
            val isOriginValid = ignoredKeywords.none { rawOrigin.equals(it, ignoreCase = true) }
            val isDestValid = ignoredKeywords.none { rawDest.equals(it, ignoreCase = true) }

            if (isOriginValid && isDestValid) {
                return "${matchedRoute.code}: $rawOrigin ⇄ $rawDest"
            }
        }

        // 2. Deteksi kata kunci terminal spesifik
        if (upper.contains("CIBIRU") && upper.contains("LEUWI")) {
            return "${matchedRoute.code}: Cibiru ⇄ Leuwipanjang"
        }
        if (upper.contains("CIBIRU") || upper.contains("ELANG")) {
            return "${matchedRoute.code}: Cibiru ⇄ Elang"
        }
        if (upper.contains("CICAHEUM") && upper.contains("LEUWI")) {
            val code = if (matchedRoute.code.startsWith("DAMRI")) matchedRoute.code else "DAMRI-01"
            return "$code: Cicaheum ⇄ Leuwipanjang"
        }
        if (upper.contains("DAGO")) {
            return "${matchedRoute.code}: Leuwipanjang ⇄ Dago"
        }
        if (upper.contains("CIBEUREUM")) {
            return "${matchedRoute.code}: Cicaheum ⇄ Cibeureum"
        }
        if (upper.contains("PARAHYANGAN") || upper.contains("KBP")) {
            return "${matchedRoute.code}: Alun-Alun ⇄ Kota Baru Parahyangan"
        }
        if (upper.contains("LEDENG")) {
            return "${matchedRoute.code}: Cicaheum ⇄ Ledeng"
        }
        if (upper.contains("ANTAPANI")) {
            return "${matchedRoute.code}: Antapani ⇄ Stasiun Hall"
        }

        // Default: gunakan kode dan nama rute resmi
        return "${matchedRoute.code}: ${matchedRoute.name}"
    }

    /**
     * Mendapatkan Plat Nomor / Unit Armada dari Isi Barcode QR
     */
    fun resolveBusPlateFromQr(qrContent: String): String? {
        val trimmed = qrContent.trim()
        if (trimmed.startsWith("LALAMPAH-BUS", ignoreCase = true)) {
            val parts = trimmed.split(":")
            if (parts.size >= 3) {
                return parts[2].trim()
            }
        }
        val plateRegex = Regex("([A-Z]{1,2}\\s?\\d{1,4}\\s?[A-Z]{1,3})")
        val match = plateRegex.find(trimmed)
        return match?.value?.trim()
    }

    private val defaultRoutes = listOf(
        TransitRoute(
            id = "tmb_1",
            code = "TMB-01",
            name = "Cibiru ⇄ Elang",
            type = TransitType.TMB,
            fare = "Rp 5.000",
            operationalHours = "05.30 - 19.00 WIB",
            intervalMinutes = 8,
            nextBusEtaMinutes = 3,
            liveBusPlate = "D 7812 AB",
            currentHalte = "Halte Soekarno-Hatta",
            stopsCount = 6,
            colorHex = 0xFF0C4A9E,
            mainTerminal = "Terminal Cibiru",
            returnTerminal = "Terminal Elang",
            stops = listOf(
                "Terminal Cibiru",
                "Halte UIN Sunan Gunung Djati",
                "Halte Metro Margahayu",
                "Halte Alun-Alun Bandung",
                "Halte Soekarno-Hatta",
                "Terminal Elang"
            ),
            fleetSchedules = listOf(
                BusFleetSchedule(
                    busCode = "TMB-01A",
                    mainTerminalName = "Terminal Cibiru",
                    terminalArrivalTime = "08:00 WIB",
                    restDurationMinutes = 20,
                    terminalDepartureTime = "08:20 WIB",
                    destinationTerminal = "Terminal Elang",
                    etaDestinationTime = "09:05 WIB",
                    status = BusOperationalStatus.RESTING_MAIN_STOP,
                    intermediateStops = listOf(
                        StopRealtimeEta("Halte UIN Cibiru", "08:28 WIB", 8, "Lancar"),
                        StopRealtimeEta("Halte Metro Margahayu", "08:35 WIB", 15, "Ramai Lancar"),
                        StopRealtimeEta("Halte Alun-Alun Bandung", "08:44 WIB", 24, "Padat Merayap"),
                        StopRealtimeEta("Halte Soekarno-Hatta", "08:52 WIB", 32, "Lancar")
                    )
                ),
                BusFleetSchedule(
                    busCode = "TMB-01B",
                    mainTerminalName = "Terminal Cibiru",
                    terminalArrivalTime = "07:45 WIB",
                    restDurationMinutes = 20,
                    terminalDepartureTime = "08:05 WIB",
                    destinationTerminal = "Terminal Elang",
                    etaDestinationTime = "08:50 WIB",
                    status = BusOperationalStatus.IN_TRANSIT,
                    intermediateStops = listOf(
                        StopRealtimeEta("Halte UIN Cibiru", "08:13 WIB", 8, "Lancar (LIVE)"),
                        StopRealtimeEta("Halte Metro Margahayu", "08:20 WIB", 15, "Lancar"),
                        StopRealtimeEta("Halte Alun-Alun Bandung", "08:29 WIB", 24, "Padat"),
                        StopRealtimeEta("Halte Soekarno-Hatta", "08:37 WIB", 32, "Lancar")
                    )
                ),
                BusFleetSchedule(
                    busCode = "TMB-01C",
                    mainTerminalName = "Terminal Cibiru",
                    terminalArrivalTime = "08:20 WIB",
                    restDurationMinutes = 20,
                    terminalDepartureTime = "08:40 WIB",
                    destinationTerminal = "Terminal Elang",
                    etaDestinationTime = "09:25 WIB",
                    status = BusOperationalStatus.DEPARTING_SOON,
                    intermediateStops = listOf(
                        StopRealtimeEta("Halte UIN Cibiru", "08:48 WIB", 8, "Lancar"),
                        StopRealtimeEta("Halte Metro Margahayu", "08:55 WIB", 15, "Ramai Lancar"),
                        StopRealtimeEta("Halte Alun-Alun Bandung", "09:04 WIB", 24, "Normal"),
                        StopRealtimeEta("Halte Soekarno-Hatta", "09:12 WIB", 32, "Lancar")
                    )
                ),
                BusFleetSchedule(
                    busCode = "TMB-01D",
                    mainTerminalName = "Terminal Cibiru",
                    terminalArrivalTime = "08:35 WIB",
                    restDurationMinutes = 20,
                    terminalDepartureTime = "08:55 WIB",
                    destinationTerminal = "Terminal Elang",
                    etaDestinationTime = "09:40 WIB",
                    status = BusOperationalStatus.STANDBY_TERMINAL,
                    intermediateStops = listOf(
                        StopRealtimeEta("Halte UIN Cibiru", "09:03 WIB", 8, "Lancar"),
                        StopRealtimeEta("Halte Metro Margahayu", "09:10 WIB", 15, "Lancar"),
                        StopRealtimeEta("Halte Alun-Alun Bandung", "09:19 WIB", 24, "Lancar"),
                        StopRealtimeEta("Halte Soekarno-Hatta", "09:27 WIB", 32, "Lancar")
                    )
                )
            )
        ),
        TransitRoute(
            id = "damri_1",
            code = "DAMRI-01",
            name = "Cicaheum ⇄ Leuwipanjang",
            type = TransitType.TMB,
            fare = "Rp 5.000",
            operationalHours = "05.00 - 20.00 WIB",
            intervalMinutes = 10,
            nextBusEtaMinutes = 4,
            liveBusPlate = "D 7921 AB",
            currentHalte = "Halte Kosambi",
            stopsCount = 6,
            colorHex = 0xFFE11D48,
            mainTerminal = "Terminal Cicaheum",
            returnTerminal = "Terminal Leuwipanjang",
            stops = listOf(
                "Terminal Cicaheum",
                "Halte A. Yani",
                "Halte Kosambi",
                "Halte Alun-Alun Bandung",
                "Halte Kebon Kelapa",
                "Terminal Leuwipanjang"
            ),
            fleetSchedules = listOf(
                BusFleetSchedule(
                    busCode = "DAMRI-01A",
                    mainTerminalName = "Terminal Cicaheum",
                    terminalArrivalTime = "08:10 WIB",
                    restDurationMinutes = 20,
                    terminalDepartureTime = "08:30 WIB",
                    destinationTerminal = "Terminal Leuwipanjang",
                    etaDestinationTime = "09:15 WIB",
                    status = BusOperationalStatus.IN_TRANSIT,
                    intermediateStops = listOf(
                        StopRealtimeEta("Halte A. Yani", "08:38 WIB", 8, "Lancar"),
                        StopRealtimeEta("Halte Kosambi", "08:45 WIB", 15, "Ramai Lancar"),
                        StopRealtimeEta("Halte Alun-Alun Bandung", "08:54 WIB", 24, "Padat"),
                        StopRealtimeEta("Halte Kebon Kelapa", "09:02 WIB", 32, "Lancar")
                    )
                )
            )
        ),
        TransitRoute(
            id = "tmp_4d",
            code = "TMP-04D",
            name = "Leuwipanjang ⇄ Dago",
            type = TransitType.TEMAN_BUS,
            fare = "Rp 4.900",
            operationalHours = "05.00 - 20.30 WIB",
            intervalMinutes = 8,
            nextBusEtaMinutes = 6,
            liveBusPlate = "D 7109 BB",
            currentHalte = "Halte Pasir Kaliki",
            stopsCount = 7,
            colorHex = 0xFF1EA75A,
            mainTerminal = "Terminal Leuwipanjang",
            returnTerminal = "Terminal Dago",
            stops = listOf(
                "Terminal Leuwipanjang",
                "Halte Pasir Kaliki",
                "Halte Istana Plaza",
                "Halte Balai Kota Bandung",
                "Halte BIP",
                "Halte Dukomsel Dago",
                "Terminal Dago"
            ),
            fleetSchedules = listOf(
                BusFleetSchedule(
                    busCode = "TMP-4D.1",
                    mainTerminalName = "Terminal Leuwipanjang",
                    terminalArrivalTime = "08:05 WIB",
                    restDurationMinutes = 20,
                    terminalDepartureTime = "08:25 WIB",
                    destinationTerminal = "Terminal Dago",
                    etaDestinationTime = "09:10 WIB",
                    status = BusOperationalStatus.RESTING_MAIN_STOP,
                    intermediateStops = listOf(
                        StopRealtimeEta("Halte Pasir Kaliki", "08:33 WIB", 8, "Lancar"),
                        StopRealtimeEta("Halte Istana Plaza", "08:42 WIB", 17, "Ramai Lancar"),
                        StopRealtimeEta("Halte Balai Kota", "08:50 WIB", 25, "Padat"),
                        StopRealtimeEta("Halte BIP", "08:57 WIB", 32, "Padat Merayap"),
                        StopRealtimeEta("Halte Dukomsel Dago", "09:03 WIB", 38, "Lancar")
                    )
                ),
                BusFleetSchedule(
                    busCode = "TMP-4D.2",
                    mainTerminalName = "Terminal Leuwipanjang",
                    terminalArrivalTime = "07:50 WIB",
                    restDurationMinutes = 20,
                    terminalDepartureTime = "08:10 WIB",
                    destinationTerminal = "Terminal Dago",
                    etaDestinationTime = "08:55 WIB",
                    status = BusOperationalStatus.IN_TRANSIT,
                    intermediateStops = listOf(
                        StopRealtimeEta("Halte Pasir Kaliki", "08:18 WIB", 8, "Lancar (LIVE)"),
                        StopRealtimeEta("Halte Istana Plaza", "08:27 WIB", 17, "Lancar"),
                        StopRealtimeEta("Halte Balai Kota", "08:35 WIB", 25, "Normal"),
                        StopRealtimeEta("Halte BIP", "08:42 WIB", 32, "Ramai"),
                        StopRealtimeEta("Halte Dukomsel Dago", "08:48 WIB", 38, "Lancar")
                    )
                ),
                BusFleetSchedule(
                    busCode = "TMP-4D.3",
                    mainTerminalName = "Terminal Leuwipanjang",
                    terminalArrivalTime = "08:20 WIB",
                    restDurationMinutes = 20,
                    terminalDepartureTime = "08:40 WIB",
                    destinationTerminal = "Terminal Dago",
                    etaDestinationTime = "09:25 WIB",
                    status = BusOperationalStatus.DEPARTING_SOON,
                    intermediateStops = listOf(
                        StopRealtimeEta("Halte Pasir Kaliki", "08:48 WIB", 8, "Lancar"),
                        StopRealtimeEta("Halte Istana Plaza", "08:57 WIB", 17, "Lancar"),
                        StopRealtimeEta("Halte Balai Kota", "09:05 WIB", 25, "Normal"),
                        StopRealtimeEta("Halte BIP", "09:12 WIB", 32, "Normal"),
                        StopRealtimeEta("Halte Dukomsel Dago", "09:18 WIB", 38, "Lancar")
                    )
                )
            )
        ),
        TransitRoute(
            id = "tmb_2",
            code = "TMB-02",
            name = "Cicaheum ⇄ Cibeureum",
            type = TransitType.TMB,
            fare = "Rp 5.000",
            operationalHours = "06.00 - 18.00 WIB",
            intervalMinutes = 15,
            nextBusEtaMinutes = 11,
            liveBusPlate = "D 7731 BD",
            currentHalte = "Halte Supratman",
            stopsCount = 5,
            colorHex = 0xFF0284C7,
            mainTerminal = "Terminal Cicaheum",
            returnTerminal = "Terminal Cibeureum",
            stops = listOf(
                "Terminal Cicaheum",
                "Halte Supratman",
                "Halte Gedung Merdeka",
                "Halte Rajawali",
                "Terminal Cibeureum"
            ),
            fleetSchedules = listOf(
                BusFleetSchedule(
                    busCode = "TMB-02A",
                    mainTerminalName = "Terminal Cicaheum",
                    terminalArrivalTime = "08:10 WIB",
                    restDurationMinutes = 20,
                    terminalDepartureTime = "08:30 WIB",
                    destinationTerminal = "Terminal Cibeureum",
                    etaDestinationTime = "09:15 WIB",
                    status = BusOperationalStatus.RESTING_MAIN_STOP,
                    intermediateStops = listOf(
                        StopRealtimeEta("Halte Supratman", "08:40 WIB", 10, "Lancar"),
                        StopRealtimeEta("Halte Gedung Merdeka", "08:52 WIB", 22, "Ramai Lancar"),
                        StopRealtimeEta("Halte Rajawali", "09:05 WIB", 35, "Lancar")
                    )
                ),
                BusFleetSchedule(
                    busCode = "TMB-02B",
                    mainTerminalName = "Terminal Cicaheum",
                    terminalArrivalTime = "07:55 WIB",
                    restDurationMinutes = 20,
                    terminalDepartureTime = "08:15 WIB",
                    destinationTerminal = "Terminal Cibeureum",
                    etaDestinationTime = "09:00 WIB",
                    status = BusOperationalStatus.IN_TRANSIT,
                    intermediateStops = listOf(
                        StopRealtimeEta("Halte Supratman", "08:25 WIB", 10, "LIVE"),
                        StopRealtimeEta("Halte Gedung Merdeka", "08:37 WIB", 22, "Lancar"),
                        StopRealtimeEta("Halte Rajawali", "08:50 WIB", 35, "Lancar")
                    )
                ),
                BusFleetSchedule(
                    busCode = "TMB-02C",
                    mainTerminalName = "Terminal Cicaheum",
                    terminalArrivalTime = "08:35 WIB",
                    restDurationMinutes = 20,
                    terminalDepartureTime = "08:55 WIB",
                    destinationTerminal = "Terminal Cibeureum",
                    etaDestinationTime = "09:40 WIB",
                    status = BusOperationalStatus.STANDBY_TERMINAL,
                    intermediateStops = listOf(
                        StopRealtimeEta("Halte Supratman", "09:05 WIB", 10, "Lancar"),
                        StopRealtimeEta("Halte Gedung Merdeka", "09:17 WIB", 22, "Lancar"),
                        StopRealtimeEta("Halte Rajawali", "09:30 WIB", 35, "Lancar")
                    )
                )
            )
        ),
        TransitRoute(
            id = "tmp_2d",
            code = "TMP-02D",
            name = "Alun-Alun ⇄ Kota Baru Parahyangan",
            type = TransitType.TEMAN_BUS,
            fare = "Rp 4.900",
            operationalHours = "05.00 - 20.00 WIB",
            intervalMinutes = 12,
            nextBusEtaMinutes = 8,
            liveBusPlate = "D 7290 XY",
            currentHalte = "Pasar Baru",
            stopsCount = 6,
            colorHex = 0xFFF59E0B,
            mainTerminal = "Halte Alun-Alun Bandung",
            returnTerminal = "Terminal Kota Baru Parahyangan",
            stops = listOf(
                "Alun-Alun Bandung",
                "Pasar Baru",
                "Stasiun Hall Bandung",
                "Cimahi Mall",
                "Padalarang",
                "Kota Baru Parahyangan"
            ),
            fleetSchedules = listOf(
                BusFleetSchedule(
                    busCode = "TMP-2D.1",
                    mainTerminalName = "Halte Alun-Alun Bandung",
                    terminalArrivalTime = "08:00 WIB",
                    restDurationMinutes = 20,
                    terminalDepartureTime = "08:20 WIB",
                    destinationTerminal = "Kota Baru Parahyangan",
                    etaDestinationTime = "09:15 WIB",
                    status = BusOperationalStatus.RESTING_MAIN_STOP,
                    intermediateStops = listOf(
                        StopRealtimeEta("Pasar Baru", "08:27 WIB", 7, "Ramai"),
                        StopRealtimeEta("Stasiun Hall Bandung", "08:34 WIB", 14, "Padat"),
                        StopRealtimeEta("Cimahi Mall", "08:50 WIB", 30, "Lancar"),
                        StopRealtimeEta("Padalarang", "09:05 WIB", 45, "Lancar")
                    )
                ),
                BusFleetSchedule(
                    busCode = "TMP-2D.2",
                    mainTerminalName = "Halte Alun-Alun Bandung",
                    terminalArrivalTime = "07:45 WIB",
                    restDurationMinutes = 20,
                    terminalDepartureTime = "08:05 WIB",
                    destinationTerminal = "Kota Baru Parahyangan",
                    etaDestinationTime = "09:00 WIB",
                    status = BusOperationalStatus.IN_TRANSIT,
                    intermediateStops = listOf(
                        StopRealtimeEta("Pasar Baru", "08:12 WIB", 7, "LIVE"),
                        StopRealtimeEta("Stasiun Hall Bandung", "08:19 WIB", 14, "Lancar"),
                        StopRealtimeEta("Cimahi Mall", "08:35 WIB", 30, "Lancar"),
                        StopRealtimeEta("Padalarang", "08:50 WIB", 45, "Lancar")
                    )
                )
            )
        ),
        TransitRoute(
            id = "angkot_08",
            code = "AK-08",
            name = "Cicaheum ⇄ Ledeng",
            type = TransitType.ANGKOT,
            fare = "Rp 5.000 - Rp 8.000",
            operationalHours = "05.00 - 21.00 WIB",
            intervalMinutes = 5,
            nextBusEtaMinutes = 2,
            liveBusPlate = "D 1944 AD",
            currentHalte = "Gedung Sate / Gasibu",
            stopsCount = 5,
            colorHex = 0xFF7C3AED,
            mainTerminal = "Terminal Cicaheum",
            returnTerminal = "Terminal Ledeng",
            stops = listOf(
                "Terminal Cicaheum",
                "Gedung Sate / Gasibu",
                "Halte Cihampelas Walk",
                "Setiabudi",
                "Terminal Ledeng"
            ),
            fleetSchedules = listOf(
                BusFleetSchedule(
                    busCode = "AK-08.1",
                    mainTerminalName = "Terminal Cicaheum",
                    terminalArrivalTime = "08:15 WIB",
                    restDurationMinutes = 20,
                    terminalDepartureTime = "08:35 WIB",
                    destinationTerminal = "Terminal Ledeng",
                    etaDestinationTime = "09:10 WIB",
                    status = BusOperationalStatus.RESTING_MAIN_STOP,
                    intermediateStops = listOf(
                        StopRealtimeEta("Gedung Sate / Gasibu", "08:46 WIB", 11, "Lancar"),
                        StopRealtimeEta("Halte Cihampelas Walk", "08:56 WIB", 21, "Padat"),
                        StopRealtimeEta("Setiabudi", "09:03 WIB", 28, "Lancar")
                    )
                ),
                BusFleetSchedule(
                    busCode = "AK-08.2",
                    mainTerminalName = "Terminal Cicaheum",
                    terminalArrivalTime = "08:00 WIB",
                    restDurationMinutes = 20,
                    terminalDepartureTime = "08:20 WIB",
                    destinationTerminal = "Terminal Ledeng",
                    etaDestinationTime = "08:55 WIB",
                    status = BusOperationalStatus.IN_TRANSIT,
                    intermediateStops = listOf(
                        StopRealtimeEta("Gedung Sate / Gasibu", "08:31 WIB", 11, "LIVE"),
                        StopRealtimeEta("Halte Cihampelas Walk", "08:41 WIB", 21, "Padat"),
                        StopRealtimeEta("Setiabudi", "08:48 WIB", 28, "Lancar")
                    )
                )
            )
        )
    )

    private val _routesState = MutableStateFlow(defaultRoutes)
    val routes: List<TransitRoute>
        get() = _routesState.value.map { r ->
            r.copy(
                fleetSchedules = createDynamicFleetSchedules(
                    baseCode = r.code,
                    originTerminal = r.mainTerminal,
                    destinationTerminal = r.returnTerminal,
                    stops = r.stops
                )
            )
        }
    val routesFlow: StateFlow<List<TransitRoute>> = _routesState.asStateFlow()

    fun updateFromBackend(backendRoutes: List<TransitRoute>) {
        if (backendRoutes.isNotEmpty()) {
            _routesState.value = backendRoutes
        }
    }

    fun updateLiveBuses(liveBuses: List<com.lalampah.app.data.api.models.BusDto>) {
        if (liveBuses.isEmpty()) return
        _routesState.value = _routesState.value.map { route ->
            val matchingBus = liveBuses.firstOrNull { it.route?.code == route.code || it.route?.id?.toString() == route.id }
            if (matchingBus != null) {
                route.copy(
                    liveBusPlate = matchingBus.plateNumber,
                    nextBusEtaMinutes = 3
                )
            } else {
                route
            }
        }
    }

    fun incrementPassenger(routeCodeOrTitle: String): Boolean {
        val target = findRoute(routeCodeOrTitle)
        _routesState.value = _routesState.value.map { r ->
            if (r.id == target.id || r.code == target.code) {
                val updatedFleets = r.fleetSchedules.mapIndexed { idx, fleet ->
                    if (fleet.status == BusOperationalStatus.IN_TRANSIT || idx == 0) {
                        val nextCount = (fleet.passengerCount + 1).coerceAtMost(fleet.maxCapacity)
                        fleet.copy(passengerCount = nextCount)
                    } else {
                        fleet
                    }
                }
                r.copy(fleetSchedules = updatedFleets)
            } else {
                r
            }
        }
        return true
    }
}
