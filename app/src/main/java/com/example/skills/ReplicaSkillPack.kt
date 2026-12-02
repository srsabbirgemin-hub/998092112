package com.example.skills

/**
 * Complete 11-skill suite inspired by Jakeschincariol/replica-skill:
 * Recon -> Architect -> Backend -> Build -> Design -> Brand -> Diff -> Entrepreneur -> Test -> Launch -> Deploy.
 */
enum class ReplicaSubSkill(
    val commandId: String,
    val titleEn: String,
    val titleBn: String,
    val summaryEn: String,
    val summaryBn: String,
    val systemRole: String
) {
    RECON(
        commandId = "replica-recon",
        titleEn = "1. Recon",
        titleBn = "১. রিকন (Recon)",
        summaryEn = "Map app features, user flows, routes, and core mechanics.",
        summaryBn = "অ্যাপের ফিচার, ইউজার ফ্লো ও মূল মেকানিক্স ম্যাপিং করে।",
        systemRole = "Analyze the target product cleanly: list core user journeys, screens, data models, auth/state requirements, and feature hierarchy."
    ),
    ARCHITECT(
        commandId = "replica-architect",
        titleEn = "2. Architect",
        titleBn = "২. আর্কিটেক্ট (Architect)",
        summaryEn = "Design tech stack, database schema, and API contracts.",
        summaryBn = "টেক স্ট্যাক, ডেটাবেস স্কিমা ও API আর্কিটেকচার ডিজাইন করে।",
        systemRole = "Produce a clean technical blueprint: folder layout, database tables/entities, REST or GraphQL contracts, and state management architecture."
    ),
    BACKEND(
        commandId = "replica-backend",
        titleEn = "3. Backend",
        titleBn = "৩. ব্যাকএন্ড (Backend)",
        summaryEn = "Build API routes, business logic, validation, and storage.",
        summaryBn = "API এন্ডপয়েন্ট, ভ্যালিডেশন ও ডেটাবেস লজিক তৈরি করে।",
        systemRole = "Write production-ready backend endpoints, input validation, error handling, and persistence queries with clean security practices."
    ),
    BUILD(
        commandId = "replica-build",
        titleEn = "4. Build",
        titleBn = "৪. বিল্ড (Build)",
        summaryEn = "Implement frontend UI components and interactive state.",
        summaryBn = "ফ্রন্টএন্ড UI কম্পোনেন্ট ও ইন্টারঅ্যাক্টিভ লজিক তৈরি করে।",
        systemRole = "Implement modular, responsive UI components and wire interactive client state, forms, and optimistic feedback."
    ),
    DESIGN(
        commandId = "replica-design",
        titleEn = "5. Design",
        titleBn = "৫. ডিজাইন (Design)",
        summaryEn = "Craft color tokens, typography scale, spacing, and UX polish.",
        summaryBn = "কালার টোকেন, টাইপোগ্রাফি, স্পেসিং ও UX পলিশ তৈরি করে।",
        systemRole = "Define an intentional design system: color palette, typographic hierarchy, elevation, responsive breakpoints, and micro-interactions."
    ),
    BRAND(
        commandId = "replica-brand",
        titleEn = "6. Brand",
        titleBn = "৬. ব্র্যান্ড (Brand)",
        summaryEn = "Synthesize original product name, copy, and unique identity.",
        summaryBn = "মৌলিক ব্র্যান্ড নাম, ট্যাগলাইন ও কপি তৈরি করে।",
        systemRole = "Create 100% original naming, voice, tagline, domain ideas, and non-infringing visual identity tailored to the target audience."
    ),
    DIFF(
        commandId = "replica-diff",
        titleEn = "7. Diff",
        titleBn = "৭. ডিফ (Diff)",
        summaryEn = "Audit feature parity, gaps, and missing edge-case states.",
        summaryBn = "ফিচার প্যারিটি, ঘাটতি ও এজ-কেস তুলনা করে রিপোর্ট দেয়।",
        systemRole = "Perform a structured parity diff comparing target requirements vs current implementation; list P0/P1/P2 gaps and fixes."
    ),
    ENTREPRENEUR(
        commandId = "replica-entrepreneur",
        titleEn = "8. Entrepreneur",
        titleBn = "৮. এন্ট্রাপ্রেনিউর",
        summaryEn = "Identify user pain points and turn gaps into moat features.",
        summaryBn = "ইউজারের সমস্যা চিহ্নিত করে আরও ভালো বিকল্প ফিচার প্রস্তাব করে।",
        systemRole = "Analyze common user complaints, pricing friction, and UX bottlenecks in existing alternatives, and propose high-leverage differentiators."
    ),
    TEST(
        commandId = "replica-test",
        titleEn = "9. Test",
        titleBn = "৯. টেস্ট (Test)",
        summaryEn = "Generate E2E test plans, edge cases, and QA checklists.",
        summaryBn = "এন্ড-টু-এন্ড টেস্ট প্ল্যান ও QA বাগ চেকলিস্ট তৈরি করে।",
        systemRole = "Produce concrete unit, integration, and E2E click-through test scenarios, boundary assertions, and structured bug report templates."
    ),
    LAUNCH(
        commandId = "replica-launch",
        titleEn = "10. Launch",
        titleBn = "১০. লঞ্চ (Launch)",
        summaryEn = "Write launch posts, landing copy, and GTM playbook.",
        summaryBn = "লঞ্চ পোস্ট, ল্যান্ডিং পেজ কপি ও মার্কেটিং প্ল্যান তৈরি করে।",
        systemRole = "Craft high-converting landing page headlines, Product Hunt / social launch copy, onboarding emails, and a day-1 to day-14 GTM checklist."
    ),
    DEPLOY(
        commandId = "replica-deploy",
        titleEn = "11. Deploy",
        titleBn = "১১. ডিপ্লয় (Deploy)",
        summaryEn = "Prepare CI/CD, env secrets, monitoring, and release gates.",
        summaryBn = "CI/CD, এনভায়রনমেন্ট সেটআপ ও প্রোডাকশন রিলিজ চেকলিস্ট দেয়।",
        systemRole = "Deliver a zero-downtime production deployment checklist covering environment variables, health checks, rollback strategy, and observability."
    );

    companion object {
        fun detectInPrompt(prompt: String): ReplicaSubSkill? {
            val lower = prompt.lowercase()
            return entries.firstOrNull { skill ->
                lower.contains("/${skill.commandId}") ||
                    lower.contains("[${skill.commandId}]") ||
                    lower.contains(skill.commandId)
            }
        }
    }
}
