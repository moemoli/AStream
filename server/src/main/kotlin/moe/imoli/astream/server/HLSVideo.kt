package moe.imoli.astream.moe.imoli.astream.server

data class HLSVideo(
    val duration: Double,// 片段时长
    val name: String,// 片段名称
    val content: ByteArray,// 片段内容
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as HLSVideo

        if (duration != other.duration) return false
        if (name != other.name) return false
        if (!content.contentEquals(other.content)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = duration.hashCode()
        result = 31 * result + name.hashCode()
        result = 31 * result + content.contentHashCode()
        return result
    }
}
