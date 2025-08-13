package moe.imoli.astream.moe.imoli.astream.server

import io.ktor.http.*
import io.ktor.server.cio.CIO
import io.ktor.server.engine.*
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.response.*
import io.ktor.server.routing.*

class HLServer(
    val port: Int = 13254,// 服务器运行端口
    val targetDuration: Int = 1,// 视频片段最大时长
    val maxList: Int = 2,// 最多存在的视频片段
    val version: Int = 3,
) {
    private var sequence: Long = 0
    // 当前视频序列

    private val videos = mutableListOf<HLSVideo>()// 视频片段列表，大小不超过targetDuration

    fun start(wait: Boolean = false) {
        //videos.add(HLSVideo(5.0, "screen", File("D:\\ai\\test.ts").readBytes()))
        embeddedServer(CIO, port) {
            routing {
                // 允许跨站
                install(CORS) {
                    anyHost()
                }
                // 视频合集
                get("/screen.m3u8") {
                    call.respondText(
                        contentType = ContentType.parse("application/vnd.apple.mpegurl"),
                        status = HttpStatusCode.OK,
                        provider = {
                            var result = """
                                #EXTM3U
                                #EXT-X-VERSION:${version}
                                
                            """.trimIndent()
                            if (videos.isNotEmpty()) {
                                result += """
                                    #EXT-X-MEDIA-SEQUENCE:${sequence - maxList}
                                    #EXT-X-TARGETDURATION:${targetDuration}
                                    
                                """.trimIndent()
                                videos.forEach { video ->
                                    result += """
                                    #EXTINF:${video.duration},
                                    video/${video.name}.ts
                                    
                                """.trimIndent()
                                }
                            }
                            return@respondText result
                        }
                    )
                }

                // 视频片段
                get("/video/{name}.ts") {
                    val name = call.parameters["name"]
                    println("try read video $name")
                    if (name != null && name.isNotBlank()) {
                        videos.forEach { video ->
                            if (video.name == name) {
                                call.respondBytes(
                                    contentType = ContentType.parse("video/mp2t"),
                                    status = HttpStatusCode.OK,
                                    provider = { video.content }
                                )
                                return@get
                            }
                        }
                        println("not found video $name")
                        call.respondBytes(
                            status = HttpStatusCode.NotFound,
                            provider = { byteArrayOf() }
                        )
                    }
                }
            }
        }.start(wait)
    }

    fun push(video: HLSVideo) {
        sequence++
        if (videos.size > maxList) {
            videos.removeAt(0)
        }
        videos.add(video)
    }

    fun getSequence(): Long {
        return sequence
    }
}