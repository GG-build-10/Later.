package com.readlater.services

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.safety.Safelist
import java.io.IOException
import java.net.URL

data class ParsedArticle(
    val title: String,
    val content: String,
    val excerpt: String,
    val imageUrl: String?,
    val author: String?,
    val siteName: String?,
    val readingTimeMinutes: Int
)

class ArticleParser {
    
    suspend fun parseUrl(url: String): ParsedArticle? = withContext(Dispatchers.IO) {
        try {
            val doc = Jsoup.connect(url)
                .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .timeout(10000)
                .get()
            
            parseDocument(doc, url)
        } catch (e: IOException) {
            null
        }
    }
    
    private fun parseDocument(doc: Document, url: String): ParsedArticle {
        val title = extractTitle(doc)
        val content = extractMainContent(doc)
        val cleanContent = cleanHtml(content)
        val excerpt = createExcerpt(cleanContent)
        val imageUrl = extractImage(doc, url)
        val author = extractAuthor(doc)
        val siteName = extractSiteName(doc, url)
        val readingTime = calculateReadingTime(cleanContent)
        
        return ParsedArticle(
            title = title,
            content = content,
            excerpt = excerpt,
            imageUrl = imageUrl,
            author = author,
            siteName = siteName,
            readingTimeMinutes = readingTime
        )
    }
    
    private fun extractTitle(doc: Document): String {
        // Try Open Graph title first
        doc.select("meta[property=og:title]").firstOrNull()?.attr("content")?.let {
            if (it.isNotBlank()) return it
        }
        
        // Try Twitter title
        doc.select("meta[name=twitter:title]").firstOrNull()?.attr("content")?.let {
            if (it.isNotBlank()) return it
        }
        
        // Fallback to HTML title
        return doc.title().ifBlank { "Untitled" }
    }
    
    private fun extractMainContent(doc: Document): String {
        // Remove unwanted elements
        doc.select("script, style, nav, header, footer, aside, .advertisement, .ad, .social-share").remove()
        
        // Try to find main article content
        val mainContent = doc.select("article").firstOrNull()
            ?: doc.select("[role=main]").firstOrNull()
            ?: doc.select(".post-content, .article-content, .entry-content, .content").firstOrNull()
            ?: doc.body()
        
        // Get paragraphs and clean them
        val paragraphs = mainContent.select("p, h1, h2, h3, h4, h5, h6, li, blockquote")
        val htmlContent = StringBuilder()
        
        paragraphs.forEach { element ->
            when (element.tagName()) {
                "p" -> htmlContent.append("<p>${element.html()}</p>\n")
                in listOf("h1", "h2", "h3", "h4", "h5", "h6") -> 
                    htmlContent.append("<${element.tagName()}>${element.text()}</${element.tagName()}>\n")
                "li" -> htmlContent.append("<li>${element.html()}</li>\n")
                "blockquote" -> htmlContent.append("<blockquote>${element.html()}</blockquote>\n")
            }
        }
        
        return htmlContent.toString()
    }
    
    private fun cleanHtml(html: String): String {
        val safelist = Safelist.relaxed()
            .addTags("h1", "h2", "h3", "h4", "h5", "h6")
            .addAttributes("img", "src", "alt")
        
        return Jsoup.clean(html, safelist)
    }
    
    private fun createExcerpt(content: String, maxLength: Int = 200): String {
        val text = Jsoup.parse(content).text()
        return if (text.length > maxLength) {
            text.substring(0, maxLength).trim() + "..."
        } else {
            text
        }
    }
    
    private fun extractImage(doc: Document, baseUrl: String): String? {
        // Try Open Graph image
        doc.select("meta[property=og:image]").firstOrNull()?.attr("content")?.let {
            if (it.isNotBlank()) return resolveUrl(it, baseUrl)
        }
        
        // Try Twitter image
        doc.select("meta[name=twitter:image]").firstOrNull()?.attr("content")?.let {
            if (it.isNotBlank()) return resolveUrl(it, baseUrl)
        }
        
        // Try to find first significant image in content
        doc.select("article img, .post-content img, .entry-content img").firstOrNull()?.let {
            val src = it.attr("src")
            if (src.isNotBlank()) return resolveUrl(src, baseUrl)
        }
        
        return null
    }
    
    private fun extractAuthor(doc: Document): String? {
        // Try various author meta tags
        doc.select("meta[name=author]").firstOrNull()?.attr("content")?.let {
            if (it.isNotBlank()) return it
        }
        
        doc.select("meta[property=article:author]").firstOrNull()?.attr("content")?.let {
            if (it.isNotBlank()) return it
        }
        
        doc.select(".author, .byline, [rel=author]").firstOrNull()?.text()?.let {
            if (it.isNotBlank()) return it
        }
        
        return null
    }
    
    private fun extractSiteName(doc: Document, url: String): String? {
        // Try Open Graph site name
        doc.select("meta[property=og:site_name]").firstOrNull()?.attr("content")?.let {
            if (it.isNotBlank()) return it
        }
        
        // Extract from URL
        return try {
            URL(url).host.removePrefix("www.")
        } catch (e: Exception) {
            null
        }
    }
    
    private fun calculateReadingTime(content: String): Int {
        val words = Jsoup.parse(content).text().split("\\s+".toRegex()).size
        val wordsPerMinute = 200
        return maxOf(1, (words / wordsPerMinute))
    }
    
    private fun resolveUrl(url: String, baseUrl: String): String {
        return try {
            if (url.startsWith("http")) {
                url
            } else {
                val base = URL(baseUrl)
                URL(base, url).toString()
            }
        } catch (e: Exception) {
            url
        }
    }
}
