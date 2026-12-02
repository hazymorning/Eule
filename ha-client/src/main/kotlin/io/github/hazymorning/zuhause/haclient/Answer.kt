package io.github.hazymorning.zuhause.haclient

/** An HTTP answer read whole: its status code and its body. */
internal class Answer(val code: Int, val bytes: ByteArray) {
    fun text(): String = bytes.decodeToString()
}
