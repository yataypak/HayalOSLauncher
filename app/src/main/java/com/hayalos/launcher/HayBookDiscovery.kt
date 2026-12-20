package com.hayalos.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.net.HttpURLConnection
import java.net.URLEncoder

internal object HayBookDiscovery {
    fun bundled(ctx:Context):List<HayBookCatalog> {
        val a=JSONArray(ctx.assets.open("haybook/catalog.json").bufferedReader().use{it.readText()})
        val preferred=mapOf(
            "Tarih ve biyografi" to listOf(148,699,1827,2484,4367),
            "Bilim ve teknoloji" to listOf(944,1227,1228,33224,39272),
            "Şiir ve tiyatro" to listOf(20,58,136,301,1045),
            "Felsefe" to listOf(1998,4363,5827,10615,19796)
        )
        val fixes=mapOf(36 to "Bilim kurgu",308 to "Macera ve gezi",834 to "Polisiye ve gizem",863 to "Polisiye ve gizem",1155 to "Polisiye ve gizem",172 to "Dünya klasikleri",46 to "Dünya klasikleri",950 to "Macera ve gezi",1364 to "Macera ve gezi",3777 to "Macera ve gezi")
        val entries=(0 until a.length()).map{val j=a.getJSONObject(it);val id=j.getInt("id");HayBookCatalog(id,j.getString("title"),j.getString("author"),fixes[id]?:j.getString("category"),j.optString("language","en"),j.getInt("year"))}
        val byId=entries.associateBy{it.id}
        val prioritized=hayBookHeritageDownloads+preferred.values.flatten().mapNotNull{byId[it]}
        return (prioritized+entries).distinctBy{it.id}
    }
    fun online(query:String,language:String,page:Int):Pair<List<HayBookCatalog>,Int> {
        val q=URLEncoder.encode(query.take(120),"UTF-8")
        val code=mapOf("Türkçe" to "tr","İngilizce" to "en","Arapça" to "ar","Almanca" to "de","Fransızca" to "fr","İspanyolca" to "es")[language]
        val lang=if(code==null)"" else "&languages="+code
        val address="https://gutendex.com/books/?copyright=false"+lang+"&page="+page.coerceIn(1,1000)+"&search="+q
        val c=URL(address).openConnection() as HttpURLConnection
        c.connectTimeout=10000;c.readTimeout=15000;c.instanceFollowRedirects=false;c.setRequestProperty("User-Agent","HayalOS HayBook/1.0")
        try{require(c.responseCode==200){"Katalog yanıtı: "+c.responseCode};val raw=c.inputStream.use{input->val out=java.io.ByteArrayOutputStream();val buf=ByteArray(8192);while(true){val n=input.read(buf);if(n<0)break;require(out.size()+n<5_000_000);out.write(buf,0,n)};out.toString("UTF-8")};val root=JSONObject(raw);val a=root.optJSONArray("results")?:JSONArray()
            val rows=(0 until a.length()).mapNotNull{i->val j=a.getJSONObject(i);val formats=j.optJSONObject("formats")?:return@mapNotNull null;if(j.optBoolean("copyright",true)||!formats.keys().asSequence().any{it.startsWith("text/plain")})return@mapNotNull null;val authors=j.optJSONArray("authors")?:JSONArray();val author=(0 until authors.length()).joinToString(", "){authors.optJSONObject(it)?.optString("name").orEmpty()};val langs=j.optJSONArray("languages")?:JSONArray();val langCode=if((0 until langs.length()).any{langs.optString(it)=="tr"})"tr" else langs.optString(0,"en");HayBookCatalog(j.getInt("id"),j.getString("title"),author,"Çevrimiçi katalog",langCode,0)}
            return rows to root.optInt("count")
        }finally{c.disconnect()}
    }
}
