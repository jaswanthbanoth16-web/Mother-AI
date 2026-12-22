package com.example.util

import com.example.data.model.AppLanguage

object MotherStrings {
    fun tagline(lang: AppLanguage): String = if (lang == AppLanguage.TE) {
        "మదర్ AI – తల్లి ప్రేమ, మేధస్సుతో కూడిన తోడు."
    } else {
        "Mother AI – A Mother's Care, Powered by Intelligence."
    }

    fun finalTagline(lang: AppLanguage): String = if (lang == AppLanguage.TE) {
        "తల్లి హృదయం. AI మేధస్సు. జీవితాంతం ఒక తోడు."
    } else {
        "A Mother's Heart. An AI's Intelligence. One Companion for Life."
    }

    fun greeting(name: String, lang: AppLanguage): String {
        val cleanName = name.ifBlank { if (lang == AppLanguage.TE) "నాన్నా" else "Dear" }
        return if (lang == AppLanguage.TE) {
            "శుభోదయం $cleanName, అమ్మ నీతో ఉంది."
        } else {
            "Hello $cleanName, Mother AI is watching over your day."
        }
    }

    fun navHome(lang: AppLanguage): String = if (lang == AppLanguage.TE) "హోమ్" else "HOME"
    fun navAiMother(lang: AppLanguage): String = if (lang == AppLanguage.TE) "అమ్మ AI" else "AI MOTHER"
    fun navActivities(lang: AppLanguage): String = if (lang == AppLanguage.TE) "కార్యక్రమాలు" else "ACTIVITIES"
    fun navReports(lang: AppLanguage): String = if (lang == AppLanguage.TE) "నివేదికలు" else "REPORTS"
    fun navSettings(lang: AppLanguage): String = if (lang == AppLanguage.TE) "సెట్టింగ్స్" else "SETTINGS"

    fun screenTimeWarning4h(lang: AppLanguage): String = if (lang == AppLanguage.TE) {
        "నాన్నా, ఈరోజు ఇప్పటికే నాలుగు గంటలు ఫోన్ వాడావు. దయచేసి అవసరమైన వాటికే వాడు."
    } else {
        "Dear, you have already used your phone for four hours today. Please reduce unnecessary usage."
    }

    fun screenTimeWarning4h30m(lang: AppLanguage): String = if (lang == AppLanguage.TE) {
        "నీ రోజువారీ స్క్రీన్ టైమ్ పరిమితికి దగ్గరవుతున్నావు. ముఖ్యమైన చదువు పని ముందుగా పూర్తి చేయి."
    } else {
        "You are getting close to your daily screen-time limit. Finish your important work first."
    }

    fun screenTimeWarning5h(lang: AppLanguage): String = if (lang == AppLanguage.TE) {
        "ఈరోజు 5 గంటల స్క్రీన్ టైమ్ పరిమితి పూర్తయింది. ఫోన్ పక్కన పెట్టి చదువుపై దృష్టి పెట్టు."
    } else {
        "Your daily screen-time target has been reached. Take a break and focus on your studies."
    }

    fun attendanceAlertMissing(studentName: String, lang: AppLanguage): String = if (lang == AppLanguage.TE) {
        "Mother AI హాజరు హెచ్చరిక: షెడ్యూల్ సమయంలో $studentName కళాశాల లొకేషన్‌లో గుర్తించబడలేదు."
    } else {
        "Mother AI Attendance Alert: $studentName has not been detected inside the registered college location during the scheduled attendance check."
    }

    fun attendanceVerified(lang: AppLanguage): String = if (lang == AppLanguage.TE) {
        "కళాశాల లొకేషన్ నిర్ధారించబడింది. మీ హాజరు నమోదైంది."
    } else {
        "College location verified. Your presence has been detected."
    }
}
