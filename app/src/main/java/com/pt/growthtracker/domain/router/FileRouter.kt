package com.pt.growthtracker.domain.router

object FileRouter {

    enum class IndicatorType { STUNTING, WASTING, UNDERWEIGHT, BMI, HEAD_CIRC }

    fun getFileName(type: IndicatorType, isBoy: Boolean, ageMonths: Int, ageWeeks: Int): String {
        return when (type) {
            IndicatorType.STUNTING -> getStuntingFile(isBoy, ageMonths, ageWeeks)
            IndicatorType.WASTING -> getWastingFile(isBoy, ageMonths)
            IndicatorType.UNDERWEIGHT -> getUnderweightFile(isBoy, ageMonths, ageWeeks)
            IndicatorType.BMI -> getBmiFile(isBoy, ageMonths, ageWeeks)
            IndicatorType.HEAD_CIRC -> getHcFile(isBoy, ageMonths, ageWeeks)
        }
    }

    private fun getStuntingFile(isBoy: Boolean, ageMonths: Int, ageWeeks: Int): String {
        return when {
            ageWeeks <= 13 && ageMonths == 0 -> 
                if (isBoy) "13_WHO_Simplified_Field_Tables_Length_Height_for_Age_BOYS_Z_0_13.json"
                else "15_WHO_Simplified_Field_Tables_Length_Height_for_Age_GIRLS_Z_0_13.json"
            ageMonths < 24 -> 
                if (isBoy) "16_WHO_Simplified_Field_Tables_Length_Height_for_Age_BOYS_Z_0_2.json"
                else "11_WHO_Simplified_Field_Tables_Length_Height_for_Age_GIRLS_Z_0_2.json"
            ageMonths <= 60 -> 
                if (isBoy) "12_WHO_Simplified_Field_Tables_Length_Height_for_Age_BOYS_Z_2_5.json"
                else "14_WHO_Simplified_Field_Tables_Length_Height_for_Age_GIRLS_Z_2_5.json"
            else -> 
                if (isBoy) "03_WHO_Simplified_Field_Tables_Stunting_5_19_Years_BOYS-Z-5-19YEARS.json"
                else "04_WHO_Simplified_Field_Tables_Stunting_5_19_Years_GIRLS-Z-5-19YEARS.json"
        }
    }

    private fun getWastingFile(isBoy: Boolean, ageMonths: Int): String {
        return if (ageMonths < 24) {
            if (isBoy) "28_WHO_Simplified_Field_Tables_WFL_WFH_WFL-BOYS-Z-0-2.json"
            else "30_WHO_Simplified_Field_Tables_WFL_WFH_WFL-GIRLS-Z-0-2.json"
        } else {
            if (isBoy) "27_WHO_Simplified_Field_Tables_WFL_WFH_WFH-BOYS-Z-2-5.json"
            else "29_WHO_Simplified_Field_Tables_WFL_WFH_WFH-GIRLS-Z-2-5.json"
        }
    }

    private fun getUnderweightFile(isBoy: Boolean, ageMonths: Int, ageWeeks: Int): String {
        return when {
            ageWeeks <= 13 && ageMonths == 0 -> 
                if (isBoy) "25_WHO_Simplified_Field_Tables_Weight_for_Age_BOYS-Z-0-13.json"
                else "23_WHO_Simplified_Field_Tables_Weight_for_Age_GIRLS-Z-0-13.json"
            ageMonths <= 60 -> 
                if (isBoy) "26_WHO_Simplified_Field_Tables_Weight_for_Age_BOYS-Z-0-5.json"
                else "24_WHO_Simplified_Field_Tables_Weight_for_Age_GIRLS-Z-0-5.json"
            else -> 
                if (isBoy) "21_WHO_Simplified_Field_Tables_Weight_for_Age_5_10_Years_BOYS-Z-5-10YEARS.json"
                else "22_WHO_Simplified_Field_Tables_Weight_for_Age_5_10_Years_GIRLS-Z-5-10YEARS.json"
        }
    }

    private fun getBmiFile(isBoy: Boolean, ageMonths: Int, ageWeeks: Int): String {
        return when {
            ageWeeks <= 13 && ageMonths == 0 -> 
                if (isBoy) "07_WHO_Simplified_Field_Tables_BMI_for_Age_BOYS-Z-0-13.json"
                else "08_WHO_Simplified_Field_Tables_BMI_for_Age_GIRLS-Z-0-13.json"
            ageMonths < 24 -> 
                if (isBoy) "06_WHO_Simplified_Field_Tables_BMI_for_Age_BOYS-Z-0-2.json"
                else "09_WHO_Simplified_Field_Tables_BMI_for_Age_GIRLS-Z-0-2.json"
            ageMonths <= 60 -> 
                if (isBoy) "05_WHO_Simplified_Field_Tables_BMI_for_Age_BOYS-Z-2-5.json"
                else "10_WHO_Simplified_Field_Tables_BMI_for_Age_GIRLS-Z-2-5.json"
            else -> 
                if (isBoy) "01_WHO_Simplified_Field_Tables_BMI_for_Age_5_19_Years_BOYS-Z_BMI_5_19.json"
                else "02_WHO_Simplified_Field_Tables_BMI_for_Age_5_19_Years_GIRLS-Z_BMI_5_19.json"
        }
    }

    private fun getHcFile(isBoy: Boolean, ageMonths: Int, ageWeeks: Int): String {
        return when {
            ageWeeks <= 13 && ageMonths == 0 -> 
                if (isBoy) "18_WHO_Simplified_Field_Tables_Head_Circumference_ZScores_BOYS_Z_0_13_WEEKS.json"
                else "20_WHO_Simplified_Field_Tables_Head_Circumference_ZScores_GIRLS_Z_0_13_WEEKS.json"
            else -> 
                if (isBoy) "17_WHO_Simplified_Field_Tables_Head_Circumference_ZScores_BOYS_Z_0_5_MONTHS.json"
                else "19_WHO_Simplified_Field_Tables_Head_Circumference_ZScores_GIRLS_Z_0_5_MONTHS.json"
        }
    }
}
