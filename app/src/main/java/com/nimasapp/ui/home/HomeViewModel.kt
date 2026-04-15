package com.nimasapp.ui.home

import androidx.lifecycle.ViewModel
import com.nimasapp.data.model.Restaurant
import com.nimasapp.data.repository.RestaurantRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HomeViewModel : ViewModel() {
    private val _restaurants = MutableStateFlow(RestaurantRepository.initialRestaurants())
    val restaurants: StateFlow<List<Restaurant>> = _restaurants.asStateFlow()
}
