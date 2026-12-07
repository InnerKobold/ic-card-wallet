package com.iccardwallet.app.data

import com.iccardwallet.app.model.SavedIcCard

interface CardStorage {
    fun loadCards(): List<SavedIcCard>
    fun saveCards(cards: List<SavedIcCard>)
}
