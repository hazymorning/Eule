package io.github.hazymorning.balm.lint

import com.android.tools.lint.client.api.IssueRegistry
import com.android.tools.lint.client.api.Vendor
import com.android.tools.lint.detector.api.CURRENT_API
import com.android.tools.lint.detector.api.Issue

class BalmIssueRegistry : IssueRegistry() {
    override val issues: List<Issue> = listOf(HardcodedTextDetector.ISSUE)
    override val api: Int = CURRENT_API
    override val minApi: Int = 10
    override val vendor: Vendor = Vendor(vendorName = "Balm")
}
