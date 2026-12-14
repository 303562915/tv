package com.tv.ball.data

enum class SourceType {
    API,      // JSON API
    API_XML,  // XML API
    WEB       // HTML 网页
}

data class VideoSourceConfig(
    val key: String,
    val name: String,
    val type: SourceType,
    val baseUrl: String
)

object VideoSourceConfigs {
    // 默认视频源配置（作为备用）
    private val defaultSources = listOf(
        VideoSourceConfig("iqiyi", "爱奇艺", SourceType.API, "https://iqiyizyapi.com/api.php/provide/vod/?ac=videolist&t={category}&pg={page}"),
        VideoSourceConfig("360zy", "360源", SourceType.API, "https://360zy5.com/api.php/provide/vod/?ac=videolist&t={category}&pg={page}&h=&ids=&wd="),
        VideoSourceConfig("ffzy5", "非凡通道", SourceType.API, "http://ffzy5.tv/api.php/provide/vod/?ac=videolist&t={category}&pg={page}"),
        // 旧域名 caiji.dbzy5.com / dbzy5.com 已无 A 记录（NXDOMAIN），换成仍在服务的 api.apibdzy.com
        VideoSourceConfig("dbzy", "豆瓣通道", SourceType.API, "https://api.apibdzy.com/api.php/provide/vod/?ac=videolist&t={category}&pg={page}"),
        VideoSourceConfig("niuniuzy3", "牛牛通道", SourceType.API, "http://niuniuzy3.com/api.php/provide/vod/?ac=videolist&t={category}&pg={page}"),
        VideoSourceConfig("hongniu", "红牛资源", SourceType.API, "https://www.hongniuzy2.com/api.php/provide/vod/?ac=videolist&t={category}&pg={page}"),
        VideoSourceConfig("libvod", "LiB", SourceType.WEB, "https://www.libvio.cc/show/{category}-{area}-{year}--{lang}----{page}---{order}.html"),
        // 原 https://103.194.185.51:51120 已连不上（TCP 超时）；keke1.app / keke2.app / keke3.app 现在整站挂
        // cdndefend 的 JS 挑战（HTTP 850），OkHttp 拿不到内容；kkys.app 是官方镜像但换成竖屏短剧模板（mxtheme），
        // 解析链不一样，暂不接。这里先指向仍在服务的官方主域，能不能解析要看后续是否补 mxtheme 解析器。
        VideoSourceConfig("keke", "可可", SourceType.WEB, "https://www.keke1.app/show/{category}-{type}-{area}-{year}-{lang}-{letter}-{order}-{page}-{extra}.html"),
        // 站点已改版成苹果CMS vii 模板：第一页 /vodtype/{cat}.html，翻页 /vodshow/{cat}-----------{page}.html
        // {page} 的分页由 VideoSourceManager.getSourceApiUrl 的 zxzj 分支自己拼，这里只当第一页模板
        VideoSourceConfig("zxzj", "在线之家", SourceType.WEB, "https://www.zxzjhd.com/vodtype/{category}.html"),
        VideoSourceConfig("dadaqu", "达达趣", SourceType.WEB, "https://www.dadaqu.me/show/{category}-{area}-{year}-{lang}-{letter}-{by}-{class}-{page}-{limit}-{order}-{extra}.html")
    )

    // 云端加载的视频源（优先使用）
    private var cloudSources: List<VideoSourceConfig>? = null

    val sources: List<VideoSourceConfig>
        get() = cloudSources ?: defaultSources

    // 从云端加载视频源配置
    suspend fun loadFromCloud() {
        try {
            val client = okhttp3.OkHttpClient.Builder()
                .connectTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
                .build()

            val request = okhttp3.Request.Builder()
                .url("https://your-server-domain.com/app/api/video_sources_json.php")
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val jsonString = response.body?.string()
                if (!jsonString.isNullOrEmpty()) {
                    val sources = parseSourcesJson(jsonString)
                    if (sources.isNotEmpty()) {
                        cloudSources = sources
                        android.util.Log.d("VideoSourceConfigs", "云端视频源加载成功: ${sources.size} 个")
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("VideoSourceConfigs", "加载云端视频源失败: ${e.message}")
        }
    }

    private fun parseSourcesJson(jsonString: String): List<VideoSourceConfig> {
        return try {
            val items = mutableListOf<VideoSourceConfig>()
            val jsonArray = org.json.JSONArray(jsonString)

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val key = obj.getString("key")
                val name = obj.getString("name")
                val typeStr = obj.getString("type")
                val type = when (typeStr) {
                    "WEB" -> SourceType.WEB
                    "API_XML" -> SourceType.API_XML
                    else -> SourceType.API
                }
                val baseUrl = obj.getString("baseUrl")

                items.add(VideoSourceConfig(key, name, type, baseUrl))
            }
            items
        } catch (e: Exception) {
            android.util.Log.e("VideoSourceConfigs", "解析视频源JSON失败: ${e.message}")
            emptyList()
        }
    }

    fun getConfig(key: String): VideoSourceConfig? {
        return sources.find { it.key == key }
    }
}
