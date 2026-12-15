package com.example.movietracker.testing

import com.example.movietracker.domain.model.CinemaShowtime
import com.example.movietracker.domain.model.GeoPoint
import com.example.movietracker.domain.model.MovieShowtimes
import com.example.movietracker.domain.model.ShowtimeDay
import com.example.movietracker.domain.model.ShowtimeSlot
import com.example.movietracker.domain.model.UserLocation

object ShowtimeFixtures {

    /**
     * Trimmed copy of a REAL SerpApi response ("Avengers: Doomsday showtimes" around Central, HK):
     * 2 days x 2 cinemas, 4 times each, plus one extra 4DX showing. Only the links were shortened.
     */
    val serpApiResponse: String = """
{
  "search_metadata": {
    "status": "Success"
  },
  "search_parameters": {
    "engine": "google",
    "q": "Avengers: Doomsday showtimes",
    "gl": "hk",
    "hl": "en"
  },
  "showtimes": [
    {
      "day": "Wed",
      "date": "16 Dec",
      "theaters": [
        {
          "name": "Emperor Cinemas (Entertainment Building)",
          "link": "https://www.google.com/search?q=Emperor+Cinemas+(Entertainment+Building)",
          "distance": "450 m",
          "address": "3/F - Entertainment Building - 30 Queens Road Central, Central, CW",
          "showing": [
            {
              "time": [
                "9:45am",
                "10:05am",
                "10:20am",
                "12:50pm"
              ],
              "type": "Standard"
            }
          ]
        },
        {
          "name": "PALACE ifc",
          "link": "https://www.google.com/search?q=PALACE+ifc",
          "distance": "650 m",
          "address": "Podium L1 - IFC Mall - 8 Finance Street, Central, CW",
          "showing": [
            {
              "time": [
                "1:00am",
                "2:10am",
                "2:30am",
                "2:50am"
              ],
              "type": "Standard"
            }
          ]
        }
      ]
    },
    {
      "day": "Thu",
      "date": "17 Dec",
      "theaters": [
        {
          "name": "Emperor Cinemas (Entertainment Building)",
          "link": "https://www.google.com/search?q=Emperor+Cinemas+(Entertainment+Building)",
          "distance": "450 m",
          "address": "3/F - Entertainment Building - 30 Queens Road Central, Central, CW",
          "showing": [
            {
              "time": [
                "10:00am",
                "10:30am",
                "12:55pm",
                "1:20pm"
              ],
              "type": "Standard"
            }
          ]
        },
        {
          "name": "PALACE ifc",
          "link": "https://www.google.com/search?q=PALACE+ifc",
          "distance": "650 m",
          "address": "Podium L1 - IFC Mall - 8 Finance Street, Central, CW",
          "showing": [
            {
              "time": [
                "4:50am",
                "5:20am",
                "7:40am",
                "8:10am"
              ],
              "type": "Standard"
            },
            {
              "time": [
                "8:00pm"
              ],
              "type": "4DX"
            }
          ]
        }
      ]
    }
  ],
  "organic_results": [
    {
      "position": 1,
      "title": "x"
    }
  ]
}
""".trimIndent()

    val centralHongKong = UserLocation(GeoPoint(22.28157, 114.15862), countryCode = "hk")

    fun showtimes(fetchedAt: Long = 0, cinemaName: String = "PALACE ifc") = MovieShowtimes(
        days = listOf(
            ShowtimeDay(
                dayLabel = "Wed",
                dateLabel = "16 Dec",
                cinemas = listOf(CinemaShowtime(cinemaName, "IFC Mall", "650 m", null, listOf(ShowtimeSlot("7:00pm", "Standard")))),
            ),
            ShowtimeDay(
                dayLabel = "Thu",
                dateLabel = "17 Dec",
                cinemas = listOf(CinemaShowtime(cinemaName, "IFC Mall", "650 m", null, listOf(ShowtimeSlot("8:00pm", "4DX")))),
            ),
        ),
        fetchedAtEpochMillis = fetchedAt,
    )
}
