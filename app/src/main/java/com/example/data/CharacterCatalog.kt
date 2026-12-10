package com.example.data

import androidx.compose.ui.graphics.Color

enum class OperatorRole(val label: String) {
    VANGUARD("Vanguard"),
    RECON("Recon"),
    SNIPER("Sniper"),
    MEDIC("Medic"),
    STRIKER("Striker"),
    JUGGERNAUT("Juggernaut")
}

enum class OperatorTier(val label: String, val accentHex: Long) {
    STANDARD("Standard", 0xFF94A3B8),
    RARE("Rare", 0xFF22D3EE),
    EPIC("Epic", 0xFFFF7A00),
    MYTHIC("Mythic", 0xFFF5C542)
}

data class BattleCharacter(
    val id: Int,
    val name: String,
    val codename: String,
    val origin: String,
    val role: OperatorRole,
    val tier: OperatorTier,
    val price: Int,
    val maxHealth: Int,
    val damage: Int,
    val speed: Float,
    val shootingRange: Float,
    val accentColor: Color
) {
    val initials: String
        get() = name.split(" ")
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .take(2)
            .joinToString("")
}

object CharacterCatalog {
    const val TOTAL_CHARACTERS = 50

    private val namesAndOrigins: List<Triple<String, String, String>> = listOf(
        Triple("Vikram Rathore", "THAR-01", "Jaipur, Rajasthan"),
        Triple("Kavya Sen", "SPECTRE", "Kolkata, West Bengal"),
        Triple("Arjun Verma", "TRISHUL", "New Delhi"),
        Triple("Zoya Khan", "MIRAGE", "Lucknow, UP"),
        Triple("Rohan Deshmukh", "MARATHA", "Pune, Maharashtra"),
        Triple("Meera Nair", "MONSOON", "Kochi, Kerala"),
        Triple("Kabir Gill", "SHER-E-P", "Amritsar, Punjab"),
        Triple("Ananya Bose", "CALCUTTA", "Howrah, West Bengal"),
        Triple("Dev Pratap", "MEWAR", "Udaipur, Rajasthan"),
        Triple("Tara Kulkarni", "SAHYADRI", "Nagpur, Maharashtra"),
        Triple("Siddharth Rao", "DECCAN", "Hyderabad, Telangana"),
        Triple("Nisha Menon", "MALABAR", "Kozhikode, Kerala"),
        Triple("Raghav Chauhan", "CHITTOR", "Jodhpur, Rajasthan"),
        Triple("Priya Subramanian", "CHOLA", "Chennai, Tamil Nadu"),
        Triple("Aarav Joshi", "GARHWAL", "Dehradun, Uttarakhand"),
        Triple("Diya Kapoor", "SHIVALIK", "Chandigarh"),
        Triple("Harshvardhan Jadeja", "KUTCH", "Rajkot, Gujarat"),
        Triple("Sana Sheikh", "CHARMINAR", "Hyderabad, Telangana"),
        Triple("Karthik Reddy", "GOLCONDA", "Vijayawada, AP"),
        Triple("Ishita Chatterjee", "BENGAL", "Siliguri, West Bengal"),
        Triple("Nikhil Sawant", "KONKAN", "Mumbai, Maharashtra"),
        Triple("Aditi Sharma", "SIACHEN", "Shimla, Himachal"),
        Triple("Yashwant Negi", "HIMALAYA", "Leh, Ladakh"),
        Triple("Pooja Hegde", "KARNATAKA", "Mangaluru, Karnataka"),
        Triple("Manish Tiwari", "GANGA", "Varanasi, UP"),
        Triple("Riya Das", "BRAHMAPUTRA", "Guwahati, Assam"),
        Triple("Varun Malhotra", "DOAB", "Ludhiana, Punjab"),
        Triple("Shreya Iyer", "KAVERI", "Coimbatore, Tamil Nadu"),
        Triple("Gaurav Pandey", "VINDHYA", "Bhopal, MP"),
        Triple("Neha Kulkarni", "RAIGAD", "Nashik, Maharashtra"),
        Triple("Surya Prakash", "NILGIRI", "Madurai, Tamil Nadu"),
        Triple("Alisha Fernandes", "MANDOVI", "Panaji, Goa"),
        Triple("Pranav Kulkarni", "SOLAPUR", "Kolhapur, Maharashtra"),
        Triple("Tanvi Patel", "SABARMATI", "Ahmedabad, Gujarat"),
        Triple("Kunal Singh", "PATLIPUTRA", "Patna, Bihar"),
        Triple("Meghna Roy", "SUNDARBAN", "Durgapur, West Bengal"),
        Triple("Deepak Bisht", "KUMAON", "Nainital, Uttarakhand"),
        Triple("Ritika Verma", "AVADH", "Kanpur, UP"),
        Triple("Samarth Gowda", "MYSURU", "Bengaluru, Karnataka"),
        Triple("Aisha Mirza", "ZABARWAN", "Srinagar, J&K"),
        Triple("Tenzin Dorje", "KARDUNG", "Kargil, Ladakh"),
        Triple("Lakshmi Pillai", "TRAVANCORE", "Thiruvananthapuram"),
        Triple("Abhishek Mishra", "KALINGA", "Bhubaneswar, Odisha"),
        Triple("Komal Yadav", "CHAMBAL", "Gwalior, MP"),
        Triple("Rajveer Brar", "SUTLEJ", "Jalandhar, Punjab"),
        Triple("Divya Krishnan", "COROMANDEL", "Trichy, Tamil Nadu"),
        Triple("Omkar Shinde", "SHIVNERI", "Thane, Maharashtra"),
        Triple("Nandini Sengupta", "HOOGHLY", "Asansol, West Bengal"),
        Triple("Veer Sangwan", "KURUKSHETRA", "Gurugram, Haryana"),
        Triple("Samrat Ashoka-X", "CHAKRA-50", "Pataliputra Command")
    )

    private val accentPalette = listOf(
        Color(0xFFFF7A00),
        Color(0xFF22D3EE),
        Color(0xFF16B364),
        Color(0xFFF5C542),
        Color(0xFFEF4444),
        Color(0xFFA855F7)
    )

    val allCharacters: List<BattleCharacter> = namesAndOrigins.mapIndexed { index, (name, codename, origin) ->
        val role = OperatorRole.entries[index % OperatorRole.entries.size]
        val tier = when {
            index == 0 -> OperatorTier.STANDARD
            index < 15 -> OperatorTier.STANDARD
            index < 30 -> OperatorTier.RARE
            index < 44 -> OperatorTier.EPIC
            else -> OperatorTier.MYTHIC
        }
        val price = when {
            index == 0 -> 0
            index < 15 -> 50 + (index - 1) * 25
            index < 30 -> 450 + (index - 15) * 40
            index < 44 -> 1100 + (index - 30) * 60
            else -> 2000 + (index - 44) * 100
        }
        // Base values directly match BattleRoyaleIndia.cs:
        // maxHealth = 100, damage = 25, playerSpeed = 6f, shootingRange = 100f
        val tierBonus = when (tier) {
            OperatorTier.STANDARD -> 0
            OperatorTier.RARE -> 1
            OperatorTier.EPIC -> 2
            OperatorTier.MYTHIC -> 3
        }
        val health = 100 + when (role) {
            OperatorRole.JUGGERNAUT -> 20 + tierBonus * 5
            OperatorRole.MEDIC -> 10 + tierBonus * 4
            else -> tierBonus * 5
        }
        val damage = 25 + when (role) {
            OperatorRole.SNIPER -> 6 + tierBonus * 2
            OperatorRole.STRIKER -> 4 + tierBonus * 2
            OperatorRole.VANGUARD -> 2 + tierBonus * 2
            else -> tierBonus
        }
        val speed = 6.0f + when (role) {
            OperatorRole.RECON -> 0.9f + tierBonus * 0.2f
            OperatorRole.STRIKER -> 0.5f + tierBonus * 0.15f
            OperatorRole.JUGGERNAUT -> -0.2f + tierBonus * 0.1f
            else -> tierBonus * 0.15f
        }
        val range = 100f + when (role) {
            OperatorRole.SNIPER -> 26f + tierBonus * 5f
            OperatorRole.RECON -> 12f + tierBonus * 4f
            else -> tierBonus * 4f
        }

        BattleCharacter(
            id = index,
            name = name,
            codename = codename,
            origin = origin,
            role = role,
            tier = tier,
            price = price,
            maxHealth = health,
            damage = damage,
            speed = speed,
            shootingRange = range,
            accentColor = accentPalette[index % accentPalette.size]
        )
    }

    fun getById(id: Int): BattleCharacter {
        return allCharacters.getOrElse(id) { allCharacters.first() }
    }
}
