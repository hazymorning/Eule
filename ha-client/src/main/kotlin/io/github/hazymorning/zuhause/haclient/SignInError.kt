package io.github.hazymorning.zuhause.haclient

public enum class SignInError {
    NotFound,
    NotHomeAssistant,
    NotSetUp,
    NeedsHttps,
    CertificateNotTrusted,
    NeedsLocalNetwork,
    Refused,
    PageFailed,
}
