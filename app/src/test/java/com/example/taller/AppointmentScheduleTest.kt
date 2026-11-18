package com.example.taller

import com.example.taller.ui.availableTimes
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class AppointmentScheduleTest {
    private val friday = LocalDate.of(2026, 11, 6)

    @Test
    fun servicesFitWithinEachWorkshopShift() {
        assertEquals(
            listOf("09:30", "11:30", "16:00"),
            availableTimes(friday, 120, friday, LocalTime.of(8, 0))
        )
    }

    @Test
    fun sameDayExcludesElapsedStartTimes() {
        assertEquals(listOf("16:00"), availableTimes(friday, 120, friday, LocalTime.of(11, 30)))
    }

    @Test
    fun rejectsPastDatesWeekendsAndServicesTooLongForEitherShift() {
        assertEquals(emptyList<String>(), availableTimes(friday.minusDays(1), 30, friday, LocalTime.NOON))
        assertEquals(emptyList<String>(), availableTimes(friday.plusDays(1), 30, friday, LocalTime.NOON))
        assertEquals(emptyList<String>(), availableTimes(friday, 300, friday, LocalTime.NOON))
    }
}
