package com.hexaro.sandboxid.core

import com.hexaro.sandboxid.model.Persona
import com.hexaro.sandboxid.model.PersonaPreset
import com.hexaro.sandboxid.model.PersonaRegion
import com.hexaro.sandboxid.model.PersonaStatus
import java.security.SecureRandom
import java.util.UUID

object PersonaGenerator {
    const val DEFAULT_DOMAIN = "hexaro.name.ng"
    private val rng = SecureRandom()

    private data class RegionPool(
        val firstNames: List<String>,
        val lastNames: List<String>,
        val streets: List<String>,
        val cities: List<Pair<String, String>>, // city to postal
        val phonePrefix: String
    )

    private val pools = mapOf(
        PersonaRegion.NG to RegionPool(
            firstNames = listOf("Tunde", "Chinedu", "Amina", "Kemi", "Seyi", "Ibrahim", "Ngozi", "Damilola", "Bola", "Yusuf", "Zainab", "Emeka"),
            lastNames = listOf("Kazeem", "Okafor", "Balogun", "Adeyemi", "Bello", "Nwosu", "Abubakar", "Olatunji", "Eze", "Lawal", "Adebayo", "Chukwu"),
            streets = listOf("Adetokunbo Ademola Cres", "Awolowo Road", "Herbert Macaulay Way", "Ahmadu Bello Way", "Allen Avenue", "Sapele Road"),
            cities = listOf("Lagos" to "100242", "Abuja" to "900211", "Benin City" to "300251", "Ibadan" to "200212", "Port Harcourt" to "500211"),
            phonePrefix = "+234 80"
        ),
        PersonaRegion.US to RegionPool(
            firstNames = listOf("Liam", "Maya", "Ethan", "Chloe", "Noah", "Zoe", "Lucas", "Aria", "Mason", "Nora", "Caleb", "Hannah"),
            lastNames = listOf("Mercer", "Hayes", "Brooks", "Bennett", "Foster", "Reed", "Parker", "Coleman", "Jenkins", "Perry", "Powell", "Long"),
            streets = listOf("Maple Ridge Rd", "Oakwood Ave", "Cedar Park Blvd", "Pinecrest Ln", "Westlake Dr", "Harbor View St"),
            cities = listOf("Austin, TX" to "78701", "Seattle, WA" to "98101", "Denver, CO" to "80202", "Raleigh, NC" to "27601", "Portland, OR" to "97204"),
            phonePrefix = "+1 (512) 55"
        ),
        PersonaRegion.UK to RegionPool(
            firstNames = listOf("Oliver", "Freya", "Arthur", "Isla", "Harry", "Sienna", "Theo", "Poppy", "Alfie", "Mila", "George", "Ruby"),
            lastNames = listOf("Wright", "Davies", "Evans", "Thomas", "Roberts", "Walker", "Hughes", "Edwards", "Green", "Hall", "Clarke", "Wood"),
            streets = listOf("Station Road", "Victoria Avenue", "Highfield Crescent", "Church Lane", "Kingsway Gardens", "Meadow Close"),
            cities = listOf("Manchester" to "M1 4BT", "Bristol" to "BS1 5TR", "Leeds" to "LS1 4AP", "Edinburgh" to "EH1 3DG", "Birmingham" to "B2 4QA"),
            phonePrefix = "+44 7700 90"
        ),
        PersonaRegion.CA to RegionPool(
            firstNames = listOf("Owen", "Claire", "Logan", "Sophie", "Nathan", "Ava", "Leo", "Elena", "Julian", "Mila", "Sam", "Grace"),
            lastNames = listOf("Tremblay", "Martin", "Roy", "Gagnon", "Wilson", "Campbell", "Stewart", "Fraser", "Scott", "Murray", "Reid", "Ross"),
            streets = listOf("King Street West", "Laurier Ave", "Granville St", "Jasper Ave", "Queen St East", "Wellington St"),
            cities = listOf("Toronto, ON" to "M5V 2T6", "Vancouver, BC" to "V6B 1H4", "Ottawa, ON" to "K1P 5G4", "Calgary, AB" to "T2P 1J9"),
            phonePrefix = "+1 (416) 55"
        ),
        PersonaRegion.DE to RegionPool(
            firstNames = listOf("Lukas", "Hannah", "Jonas", "Lea", "Felix", "Mia", "Leon", "Sofia", "Paul", "Clara", "Max", "Laura"),
            lastNames = listOf("Weber", "Meyer", "Wagner", "Becker", "Hoffmann", "Schulz", "Koch", "Richter", "Klein", "Wolf", "Neumann", "Braun"),
            streets = listOf("Berliner Strasse", "Hauptstrasse", "Lindenweg", "Goethestrasse", "Bahnhofstrasse", "Schillerplatz"),
            cities = listOf("Berlin" to "10115", "Munich" to "80331", "Hamburg" to "20095", "Cologne" to "50667", "Frankfurt" to "60311"),
            phonePrefix = "+49 151 23"
        )
    )

    private val bios = listOf(
        "Coffee, side projects, and late-night playlists.",
        "Building small tools & learning something new every week.",
        "Digital minimalist. Mostly here for tech & design.",
        "Exploring indie software, books, and good food.",
        "Quiet observer. Weekend photographer & gamer.",
        "Testing ideas, shipping fast, keeping things simple."
    )

    private val companies = listOf(
        "Northstar Labs", "Kestrel Digital", "Vektor Studio", "Brightline Ops",
        "Copperfield Tech", "Helios Systems", "Signalcraft", "Pebbleworks"
    )

    private val roles = listOf(
        "Product Designer", "Backend Engineer", "QA Analyst", "Growth Lead",
        "Independent Researcher", "Full-Stack Developer", "Operations Specialist"
    )

    fun generatePersona(
        preset: PersonaPreset = PersonaPreset.SOCIAL,
        serviceName: String = "",
        packageName: String = "",
        tags: List<String> = emptyList(),
        isEmailUsed: (String) -> Boolean = { false },
        isHandleUsed: (String) -> Boolean = { false }
    ): Persona {
        val region = PersonaRegion.entries[rng.nextInt(PersonaRegion.entries.size)]
        val pool = pools.getValue(region)
        val first = pool.firstNames[rng.nextInt(pool.firstNames.size)]
        val last = pool.lastNames[rng.nextInt(pool.lastNames.size)]
        val fullName = "$first $last"
        val email = generateUniqueEmail(first, last, isEmailUsed)
        val handle = generateUniqueHandle(first, last, isHandleUsed)
        val password = generatePassword(length = if (preset == PersonaPreset.SAAS) 20 else 16)
        val cityPair = pool.cities[rng.nextInt(pool.cities.size)]
        val streetNum = 10 + rng.nextInt(240)
        val phone = when (region) {
            PersonaRegion.NG -> "${pool.phonePrefix}${1 + rng.nextInt(8)} ${100 + rng.nextInt(899)} ${1000 + rng.nextInt(8999)}"
            PersonaRegion.US, PersonaRegion.CA -> "${pool.phonePrefix}${rng.nextInt(10)}-${1000 + rng.nextInt(8999)}"
            PersonaRegion.UK -> "${pool.phonePrefix}0${100 + rng.nextInt(899)}"
            PersonaRegion.DE -> "${pool.phonePrefix}${100000 + rng.nextInt(899999)}"
        }
        val birthYear = 1988 + rng.nextInt(17)
        val birthMonth = 1 + rng.nextInt(12)
        val birthDay = 1 + rng.nextInt(28)
        val birthday = "%04d-%02d-%02d".format(birthYear, birthMonth, birthDay)

        val now = System.currentTimeMillis()
        return Persona(
            id = UUID.randomUUID().toString(),
            serviceName = serviceName.trim(),
            packageName = packageName.trim(),
            tags = tags.ifEmpty { listOf(preset.label) },
            preset = preset,
            region = region,
            status = PersonaStatus.ACTIVE,
            fullName = if (preset == PersonaPreset.MINIMAL) "" else fullName,
            displayName = if (preset == PersonaPreset.SOCIAL) "$first ${last.first()}." else "",
            email = email,
            username = handle,
            password = password,
            birthday = if (preset == PersonaPreset.SOCIAL) birthday else "",
            bio = if (preset == PersonaPreset.SOCIAL) bios[rng.nextInt(bios.size)] else "",
            company = if (preset == PersonaPreset.SAAS) companies[rng.nextInt(companies.size)] else "",
            role = if (preset == PersonaPreset.SAAS) roles[rng.nextInt(roles.size)] else "",
            streetAddress = if (preset == PersonaPreset.SHOPPING) "$streetNum ${pool.streets[rng.nextInt(pool.streets.size)]}" else "",
            city = if (preset == PersonaPreset.SHOPPING) cityPair.first else "",
            postalCode = if (preset == PersonaPreset.SHOPPING) cityPair.second else "",
            phone = if (preset == PersonaPreset.SHOPPING) phone else "",
            createdAt = now,
            updatedAt = now
        )
    }

    fun generateUniqueEmail(
        firstName: String,
        lastName: String,
        isEmailUsed: (String) -> Boolean
    ): String {
        val cleanFirst = firstName.lowercase().filter { it.isLetter() }.ifEmpty { "alex" }
        val cleanLast = lastName.lowercase().filter { it.isLetter() }.ifEmpty { "cole" }
        repeat(50) { attempt ->
            val suffix = if (attempt < 20) {
                (10 + rng.nextInt(89)).toString()
            } else {
                (1000 + rng.nextInt(8999)).toString()
            }
            val candidate = "$cleanFirst.$cleanLast$suffix@$DEFAULT_DOMAIN"
            if (!isEmailUsed(candidate)) return candidate
        }
        return "$cleanFirst.$cleanLast.${System.currentTimeMillis() % 100000}@$DEFAULT_DOMAIN"
    }

    fun generateUniqueHandle(
        firstName: String,
        lastName: String,
        isHandleUsed: (String) -> Boolean
    ): String {
        val f = firstName.lowercase().filter { it.isLetter() }.ifEmpty { "user" }
        val l = lastName.lowercase().filter { it.isLetter() }.ifEmpty { "id" }
        repeat(50) {
            val num = 10 + rng.nextInt(899)
            val candidate = when (rng.nextInt(3)) {
                0 -> "${f}_${l.take(4)}$num"
                1 -> "$f.${l.take(3)}$num"
                else -> "${f.take(3)}$l$num"
            }
            if (!isHandleUsed(candidate)) return candidate
        }
        return "${f}_${System.currentTimeMillis() % 100000}"
    }

    fun generatePassword(length: Int = 18, includeSymbols: Boolean = true): String {
        val upper = "ABCDEFGHJKLMNPQRSTUVWXYZ"
        val lower = "abcdefghijkmnopqrstuvwxyz"
        val digits = "23456789"
        val symbols = "!@#\$%^&*-_=+"
        val all = buildString {
            append(upper).append(lower).append(digits)
            if (includeSymbols) append(symbols)
        }
        val chars = mutableListOf<Char>()
        chars += upper[rng.nextInt(upper.length)]
        chars += lower[rng.nextInt(lower.length)]
        chars += digits[rng.nextInt(digits.length)]
        if (includeSymbols) chars += symbols[rng.nextInt(symbols.length)]

        while (chars.size < length.coerceAtLeast(10)) {
            chars += all[rng.nextInt(all.length)]
        }
        chars.shuffle(rng)
        return chars.joinToString("")
    }
}
