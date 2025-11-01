package us.jojonosaur.cctracker.utils

import java.util.Calendar

/**
 * Utility for calculating billing cycle dates and filtering transactions.
 */
object BillingCycleUtils {

    /**
     * Calculate the start and end timestamps for the current billing cycle.
     *
     * @param billingDayOfMonth The day of the month when billing cycle starts (1-31)
     * @return Pair of (startTimestamp, endTimestamp)
     */
    fun getCurrentBillingCycle(billingDayOfMonth: Int): Pair<Long, Long> {
        val calendar = Calendar.getInstance()
        val today = calendar.get(Calendar.DAY_OF_MONTH)

        // Set to billing day of current month
        calendar.set(Calendar.DAY_OF_MONTH, billingDayOfMonth)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val cycleStart: Calendar
        val cycleEnd: Calendar

        if (today >= billingDayOfMonth) {
            // Current cycle: billing day of this month to billing day of next month
            cycleStart = calendar.clone() as Calendar
            cycleEnd = calendar.clone() as Calendar
            cycleEnd.add(Calendar.MONTH, 1)
        } else {
            // Current cycle: billing day of last month to billing day of this month
            cycleEnd = calendar.clone() as Calendar
            cycleStart = calendar.clone() as Calendar
            cycleStart.add(Calendar.MONTH, -1)
        }

        // Set end time to 23:59:59.999
        cycleEnd.set(Calendar.HOUR_OF_DAY, 23)
        cycleEnd.set(Calendar.MINUTE, 59)
        cycleEnd.set(Calendar.SECOND, 59)
        cycleEnd.set(Calendar.MILLISECOND, 999)

        return Pair(cycleStart.timeInMillis, cycleEnd.timeInMillis)
    }

    /**
     * Get the previous billing cycle dates.
     */
    fun getPreviousBillingCycle(billingDayOfMonth: Int): Pair<Long, Long> {
        val (currentStart, _) = getCurrentBillingCycle(billingDayOfMonth)
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = currentStart

        // Go back one month
        calendar.add(Calendar.MONTH, -1)
        val previousStart = calendar.timeInMillis

        // End is one millisecond before current start
        val previousEnd = currentStart - 1

        return Pair(previousStart, previousEnd)
    }

    /**
     * Check if a timestamp falls within the current billing cycle.
     */
    fun isInCurrentBillingCycle(timestamp: Long, billingDayOfMonth: Int): Boolean {
        val (start, end) = getCurrentBillingCycle(billingDayOfMonth)
        return timestamp in start..end
    }

    /**
     * Format billing cycle dates for display.
     */
    fun formatBillingCycleDates(billingDayOfMonth: Int): String {
        val (start, end) = getCurrentBillingCycle(billingDayOfMonth)
        val startCal = Calendar.getInstance().apply { timeInMillis = start }
        val endCal = Calendar.getInstance().apply { timeInMillis = end }

        val startMonth = startCal.getDisplayName(Calendar.MONTH, Calendar.SHORT, java.util.Locale.getDefault())
        val endMonth = endCal.getDisplayName(Calendar.MONTH, Calendar.SHORT, java.util.Locale.getDefault())
        val startDay = startCal.get(Calendar.DAY_OF_MONTH)
        val endDay = endCal.get(Calendar.DAY_OF_MONTH)

        return "$startMonth $startDay - $endMonth $endDay"
    }

    /**
     * Determine which month (year, month) a billing cycle primarily belongs to.
     * Returns the month that contains the most days of the billing period.
     */
    fun getPrimaryMonthForBillingCycle(billingDayOfMonth: Int): Pair<Int, Int> {
        val (start, end) = getCurrentBillingCycle(billingDayOfMonth)
        val startCal = Calendar.getInstance().apply { timeInMillis = start }
        val endCal = Calendar.getInstance().apply { timeInMillis = end }

        val startYear = startCal.get(Calendar.YEAR)
        val startMonth = startCal.get(Calendar.MONTH)
        val endYear = endCal.get(Calendar.YEAR)
        val endMonth = endCal.get(Calendar.MONTH)

        // If same month, easy
        if (startYear == endYear && startMonth == endMonth) {
            return Pair(startYear, startMonth)
        }

        // Calculate days in each month
        val startMonthEnd = Calendar.getInstance().apply {
            set(startYear, startMonth, 1)
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
        }

        val daysInStartMonth = ((startMonthEnd.timeInMillis - start) / (24 * 60 * 60 * 1000)).toInt() + 1
        val daysInEndMonth = endCal.get(Calendar.DAY_OF_MONTH)

        // Return month with more days
        return if (daysInStartMonth >= daysInEndMonth) {
            Pair(startYear, startMonth)
        } else {
            Pair(endYear, endMonth)
        }
    }

    /**
     * Get month filter range (start and end timestamps for a given month).
     */
    fun getMonthRange(year: Int, month: Int): Pair<Long, Long> {
        val startCal = Calendar.getInstance().apply {
            set(year, month, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val endCal = Calendar.getInstance().apply {
            set(year, month, 1)
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }

        return Pair(startCal.timeInMillis, endCal.timeInMillis)
    }
}

