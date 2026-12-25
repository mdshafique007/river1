package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.R

enum class BookingStatus(val label: String) {
    UPCOMING("Upcoming"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
}

enum class RateMode(val label: String) {
    HOURLY("Pay Per Hour"),
    CREDIT_PASS("Use Hour Pass"),
}

data class SimulatorBay(
    val id: String,
    val name: String,
    val shortName: String,
    val tag: String,
    val description: String,
    val technology: String,
    val maxPlayers: Int,
    val hourlyRate: Double,
    val peakExtraPerHour: Double,
    val features: List<String>,
    @DrawableRes val imageRes: Int,
)

data class SessionPackage(
    val id: String,
    val name: String,
    val hours: Int,
    val price: Double,
    val regularPrice: Double,
    val badge: String,
    val description: String,
) {
    val savings: Double get() = (regularPrice - price).coerceAtLeast(0.0)
    val effectiveHourlyRate: Double get() = if (hours > 0) price / hours else price
}

data class VirtualCourse(
    val id: String,
    val name: String,
    val region: String,
    val par: Int,
    val style: String,
)

@Entity(tableName = "bookings")
data class BookingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val confirmationCode: String,
    val bayId: String,
    val bayName: String,
    val dateKey: String,
    val startHour: Int,
    val durationHours: Int,
    val players: Int,
    val virtualCourse: String,
    val guestName: String,
    val guestContact: String,
    val rateMode: String,
    val hoursCreditsUsed: Int,
    val totalPrice: Double,
    val peakSurcharge: Double,
    val discountAmount: Double,
    val status: String,
    val isDemoReserved: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun occupiesHour(hour: Int): Boolean {
        return status == BookingStatus.UPCOMING.name &&
            hour >= startHour &&
            hour < startHour + durationHours
    }
}

@Entity(tableName = "pass_wallet")
data class PassWalletEntity(
    @PrimaryKey val id: Int = 1,
    val remainingHours: Int = 0,
    val totalPurchasedHours: Int = 0,
    val lastPackName: String = "No active pass",
    val updatedAt: Long = System.currentTimeMillis(),
)

data class PriceBreakdown(
    val baseSubtotal: Double,
    val peakSurcharge: Double,
    val multiHourDiscount: Double,
    val creditCoverage: Double,
    val totalDue: Double,
    val hoursCreditsNeeded: Int,
)

object ClubCatalog {
    const val OPEN_HOUR = 8
    const val CLOSE_HOUR = 21 // Last bookable 1-hour slot starts at 20 (8 PM – 9 PM)
    val PEAK_HOURS = setOf(11, 12, 13, 17, 18, 19)

    val bays = listOf(
        SimulatorBay(
            id = "bay_trackman",
            name = "Bay 1 · Tour Radar Suite",
            shortName = "Bay 1 · Tour",
            tag = "Most Popular",
            description = "Dual-radar launch monitor with Tour-grade spin, ball speed, and swing camera replay.",
            technology = "Dual Radar + 4K Impact",
            maxPlayers = 4,
            hourlyRate = 55.0,
            peakExtraPerHour = 10.0,
            features = listOf("Club & Ball Data", "Left & Right Hand", "Swing Video"),
            imageRes = R.drawable.img_bay_trackman,
        ),
        SimulatorBay(
            id = "bay_executive",
            name = "Bay 2 · Executive Club Suite",
            shortName = "Bay 2 · Exec",
            tag = "Private Suite",
            description = "Enclosed walnut-paneled private suite designed for focused coaching, fittings, or quiet rounds.",
            technology = "Overhead Photometric",
            maxPlayers = 4,
            hourlyRate = 68.0,
            peakExtraPerHour = 12.0,
            features = listOf("Private Lounge", "Auto Tee System", "Putting Turf"),
            imageRes = R.drawable.img_bay_executive,
        ),
        SimulatorBay(
            id = "bay_group",
            name = "Bay 3 · Social Lounge Bay",
            shortName = "Bay 3 · Lounge",
            tag = "Best for Groups",
            description = "Extra-wide curved panorama screen with booth seating for group scrambles and friendly leagues.",
            technology = "Wide Curved 16ft Screen",
            maxPlayers = 6,
            hourlyRate = 75.0,
            peakExtraPerHour = 15.0,
            features = listOf("Seats Up to 6", "Curved Screen", "Games & Leagues"),
            imageRes = R.drawable.img_bay_group,
        ),
    )

    val packages = listOf(
        SessionPackage(
            id = "pack_4hr",
            name = "4-Hour Flex Pack",
            hours = 4,
            price = 199.0,
            regularPrice = 240.0,
            badge = "Save \$41",
            description = "Four redeemable simulator hours valid on any bay, peak or off-peak.",
        ),
        SessionPackage(
            id = "pack_10hr",
            name = "10-Hour Season Pack",
            hours = 10,
            price = 449.0,
            regularPrice = 600.0,
            badge = "Best Value",
            description = "Ten simulator hours ideal for winter leagues, regular practice, or foursomes.",
        ),
    )

    val virtualCourses = listOf(
        VirtualCourse("course_coastal", "Ocean Bluff Links", "Coastal California", 72, "Links"),
        VirtualCourse("course_parkland", "River Meadows CC", "Mid-Atlantic", 71, "Parkland"),
        VirtualCourse("course_highlands", "St. Mercer Old Course", "Scottish Coast", 72, "Classic Links"),
        VirtualCourse("course_desert", "Red Mesa Canyon", "Southwest", 72, "Desert"),
        VirtualCourse("course_range", "Pro Practice Range", "Shot Lab", 0, "Practice"),
    )

    fun bayById(id: String): SimulatorBay = bays.firstOrNull { it.id == id } ?: bays.first()

    fun isPeakHour(hour: Int): Boolean = hour in PEAK_HOURS

    fun calculatePrice(
        bay: SimulatorBay,
        startHour: Int,
        durationHours: Int,
        rateMode: RateMode,
        availableCredits: Int,
    ): PriceBreakdown {
        val hoursRange = startHour until (startHour + durationHours)
        val baseSubtotal = bay.hourlyRate * durationHours
        val peakSurcharge = hoursRange.count { isPeakHour(it) } * bay.peakExtraPerHour
        val multiHourDiscount = if (durationHours >= 3) 20.0 else if (durationHours == 2) 10.0 else 0.0
        val preCreditTotal = (baseSubtotal + peakSurcharge - multiHourDiscount).coerceAtLeast(0.0)

        return if (rateMode == RateMode.CREDIT_PASS && availableCredits >= durationHours) {
            PriceBreakdown(
                baseSubtotal = baseSubtotal,
                peakSurcharge = peakSurcharge,
                multiHourDiscount = multiHourDiscount,
                creditCoverage = preCreditTotal,
                totalDue = 0.0,
                hoursCreditsNeeded = durationHours,
            )
        } else {
            PriceBreakdown(
                baseSubtotal = baseSubtotal,
                peakSurcharge = peakSurcharge,
                multiHourDiscount = multiHourDiscount,
                creditCoverage = 0.0,
                totalDue = preCreditTotal,
                hoursCreditsNeeded = 0,
            )
        }
    }
}
