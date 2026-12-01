package io.github.hazymorning.zuhause.haclient

/** What the address check found at an entered address. */
public sealed interface CheckResult {
    public data class HomeAssistant(public val address: Address) : CheckResult

    public data class Failed(public val error: SignInError) : CheckResult
}
