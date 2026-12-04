package com.onehgtv.boosterkeys

import android.service.textservice.SpellCheckerService
import android.view.textservice.SuggestionsInfo
import android.view.textservice.TextInfo

// Registers BoosterKeys as a valid text service so Android grants UserDictionary write access
class BoosterSpellChecker : SpellCheckerService() {
    override fun createSession(): Session {
        return object : Session() {
            override fun onCreate() {}
            override fun onGetSuggestions(textInfo: TextInfo?, suggestionsLimit: Int): SuggestionsInfo {
                return SuggestionsInfo(0, emptyArray())
            }
        }
    }
}
