package fr.offtrack.app

import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL

data class PodcastEpisode(val title: String, val description: String, val audioUrl: String, val published: String)

object PodcastFeedRepository {
    suspend fun load(url: String): List<PodcastEpisode> = withContext(Dispatchers.IO) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000
            readTimeout = 15000
            setRequestProperty("User-Agent", "OffTrackAndroid/1.0")
        }
        try {
            connection.inputStream.use { input ->
                val parser = Xml.newPullParser()
                parser.setInput(input, null)
                val episodes = mutableListOf<PodcastEpisode>()
                var insideItem = false
                var title = ""
                var description = ""
                var audio = ""
                var published = ""
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> when (parser.name.lowercase()) {
                            "item" -> { insideItem = true; title = ""; description = ""; audio = ""; published = "" }
                            "title" -> if (insideItem) title = parser.nextText().trim()
                            "description", "encoded" -> if (insideItem) description = parser.nextText().replace(Regex("<[^>]*>"), " ").trim()
                            "pubdate" -> if (insideItem) published = parser.nextText().trim()
                            "enclosure" -> if (insideItem) audio = parser.getAttributeValue(null, "url") ?: ""
                            "content" -> if (insideItem && audio.isBlank()) audio = parser.getAttributeValue("http://search.yahoo.com/mrss/", "url") ?: ""
                        }
                        XmlPullParser.END_TAG -> if (parser.name.equals("item", true)) {
                            if (title.isNotBlank() && audio.startsWith("http")) episodes.add(PodcastEpisode(title, description, audio, published))
                            insideItem = false
                        }
                    }
                    event = parser.next()
                }
                episodes
            }
        } finally {
            connection.disconnect()
        }
    }
}
