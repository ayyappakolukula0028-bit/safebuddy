package com.example.data

enum class ConcernLevel(val displayLabel: String) {
    HIGH_CONCERN("High Concern"),
    MEDIUM_CONCERN("Medium Concern"),
    LOWER_CONCERN("Lower Concern"),
}

data class ScamAnalysisResult(
    val concernLevel: ConcernLevel,
    val headline: String,
    val warningSigns: List<String>,
    val simpleExplanation: String,
    val safeNextSteps: List<String>,
    val uncertaintyNotice: String,
    val detectedLinks: List<String> = emptyList(),
)

data class SampleScamMessage(
    val id: String,
    val chipLabel: String,
    val categoryHint: String,
    val message: String,
)

enum class SafetyGuideId(val routeId: String) {
    UPI_BANK("upi_bank"),
    TRADING_CRYPTO("trading_crypto"),
    TEEN_SAFETY("teen_safety");

    companion object {
        fun fromRouteId(routeId: String?): SafetyGuideId =
            entries.firstOrNull { it.routeId == routeId } ?: UPI_BANK
    }
}

data class GuideTip(
    val title: String,
    val detail: String,
)

data class SafetyGuide(
    val id: SafetyGuideId,
    val title: String,
    val subtitle: String,
    val goldenRule: String,
    val commonRedFlags: List<GuideTip>,
    val safeHabits: List<GuideTip>,
    val whatToDoIfTargeted: List<String>,
)

object SafeBuddySamples {
    val sampleMessages: List<SampleScamMessage> = listOf(
        SampleScamMessage(
            id = "upi_refund",
            chipLabel = "UPI Scam",
            categoryHint = "Fake cashback / collect request",
            message = "Dear Customer, your Electricity Bill of Rs. 2,450 is overdue and power will be disconnected tonight at 9:30 PM. Immediately update payment via UPI link http://ebill-quickverify.example/pay or call our officer at 98XXXXXX12. Enter your UPI PIN to receive a Rs. 500 cashback refund."
        ),
        SampleScamMessage(
            id = "fake_job",
            chipLabel = "Fake Job",
            categoryHint = "Part-time task / upfront fee",
            message = "Hi! Part-time work from home job: earn Rs. 3,000 to Rs. 8,000 daily just by liking YouTube videos and rating hotels. No experience needed! Message our HR manager on Telegram @FastEarnHR_Desk. To unlock VIP tasks and double your payout, deposit a refundable Rs. 1,000 registration fee first."
        ),
        SampleScamMessage(
            id = "trading_crypto",
            chipLabel = "Trading Scam",
            categoryHint = "Guaranteed returns / fake app",
            message = "CONGRATULATIONS! You are invited to our VIP Stock & Crypto Profit Group. Our AI signals guarantee 25% weekly returns with zero risk! Transfer USDT or Rs. 15,000 to join today. Download our private APK trading app from http://vip-profit-app.example/install and share your wallet recovery words if asked for support verification."
        ),
    )
}

object SafeBuddyGuides {
    val upiBankGuide = SafetyGuide(
        id = SafetyGuideId.UPI_BANK,
        title = "Bank and UPI Safety",
        subtitle = "Protect your bank account, debit cards, and UPI apps from everyday fraud.",
        goldenRule = "You NEVER need to enter your UPI PIN, scan a QR code, or approve a collect request to RECEIVE money. Your UPI PIN is only for sending money.",
        commonRedFlags = listOf(
            GuideTip(
                title = "Urgent disconnection or KYC threats",
                detail = "Messages claiming your SIM, bank account, or electricity will be cut off tonight unless you click a link immediately."
            ),
            GuideTip(
                title = "Fake 'cashback' or refund requests",
                detail = "Scammers send a collect request or QR code claiming it will credit a prize, OLX payment, or refund."
            ),
            GuideTip(
                title = "Screen-sharing support calls",
                detail = "Fake customer care agents ask you to install remote-access apps like AnyDesk or TeamViewer to 'fix' a payment."
            ),
            GuideTip(
                title = "Shortened or lookalike bank links",
                detail = "Links with misspelled bank names or random endings asking for card details, net-banking passwords, or OTPs."
            ),
        ),
        safeHabits = listOf(
            GuideTip(
                title = "Verify inside the official app",
                detail = "If someone claims a payment failed or your KYC expired, close the message and open your bank or UPI app directly."
            ),
            GuideTip(
                title = "Search customer care numbers safely",
                detail = "Never trust phone numbers sent via SMS, WhatsApp, or random social media replies. Check the back of your card or the official app."
            ),
            GuideTip(
                title = "Turn on transaction alerts & limits",
                detail = "Keep daily UPI/card spending limits moderate and enable SMS/email alerts for every transaction."
            ),
        ),
        whatToDoIfTargeted = listOf(
            "Stop talking to the sender and do NOT enter your PIN, OTP, or CVV.",
            "Take screenshots of the message, phone number, UPI ID, and transaction reference (UTR).",
            "If money left your account, call 1930 immediately and report on cybercrime.gov.in.",
            "Call your bank's official helpline to freeze the card or account right away.",
        ),
    )

    val tradingCryptoGuide = SafetyGuide(
        id = SafetyGuideId.TRADING_CRYPTO,
        title = "Trading and Crypto Safety",
        subtitle = "Spot guaranteed-return schemes, cloned trading apps, and wallet drains.",
        goldenRule = "Real investments always carry risk. Anyone promising 'guaranteed daily or weekly profits' or asking for your crypto seed phrase is trying to scam you.",
        commonRedFlags = listOf(
            GuideTip(
                title = "'Guaranteed' high returns with zero risk",
                detail = "Promises like '20% weekly profit', 'double your money in 7 days', or 'secret institutional tips' are classic fraud hooks."
            ),
            GuideTip(
                title = "WhatsApp/Telegram VIP tip groups",
                detail = "Groups filled with fake screenshots and bot members praising a 'professor' or 'mentor' who directs everyone to deposit money."
            ),
            GuideTip(
                title = "Private APK downloads",
                detail = "Links telling you to sideload a trading app outside Google Play. Fake apps show imaginary profits until you try to withdraw."
            ),
            GuideTip(
                title = "Withdrawal 'tax' or unlock fees",
                detail = "When you try to take out money, the scammer demands extra 'GST', 'margin fee', or 'gas verification' payments."
            ),
            GuideTip(
                title = "Requests for seed phrases or private keys",
                detail = "Anyone who has your 12-word or 24-word recovery phrase can instantly empty your entire crypto wallet."
            ),
        ),
        safeHabits = listOf(
            GuideTip(
                title = "Check SEBI registration before investing",
                detail = "In India, verify brokers and investment advisers directly on the official SEBI website before sending any money."
            ),
            GuideTip(
                title = "Install apps only from official stores",
                detail = "Never install trading apps from links shared in Telegram, WhatsApp, or social media ads."
            ),
            GuideTip(
                title = "Pause before sending more money",
                detail = "If a platform demands an extra upfront deposit to withdraw your own balance, stop paying immediately—it is a common trap."
            ),
        ),
        whatToDoIfTargeted = listOf(
            "Do NOT pay any additional 'unlock fee' or 'withdrawal tax'—it will not release your funds.",
            "Save wallet addresses, bank transfer details, chat screenshots, and app names.",
            "If you shared your seed phrase, move remaining funds (if any) to a brand-new wallet right away.",
            "Report financial cyber fraud immediately at 1930 and cybercrime.gov.in.",
        ),
    )

    val teenSafetyGuide = SafetyGuide(
        id = SafetyGuideId.TEEN_SAFETY,
        title = "Teen Online Safety",
        subtitle = "Stay safe on social media, group chats, gaming apps, and DMs.",
        goldenRule = "Real friends and trustworthy adults never pressure you to keep secrets, send private photos, or send money/gift cards fast.",
        commonRedFlags = listOf(
            GuideTip(
                title = "Strangers moving chats quickly",
                detail = "Someone you met in a game or comment section insisting you switch to a private disappearing-message app right away."
            ),
            GuideTip(
                title = "Blackmail or 'sextortion' threats",
                detail = "Threats to share private or edited images with your school, friends, or family unless you pay money or send more pictures."
            ),
            GuideTip(
                title = "Free game coins, skins, or giveaway links",
                detail = "Messages offering free Robux, UC, diamonds, or concert tickets if you log in on a strange link or share an OTP."
            ),
            GuideTip(
                title = "Online harassment or impersonation",
                detail = "Fake accounts pretending to be you, cruel group-chat rumors, or repeated threatening messages."
            ),
        ),
        safeHabits = listOf(
            GuideTip(
                title = "Lock down privacy settings",
                detail = "Keep accounts private, turn off location sharing in posts, and use strong unique passwords with 2-step verification."
            ),
            GuideTip(
                title = "Mute, block, and save evidence",
                detail = "Before blocking someone who harasses or threatens you, take clear screenshots of usernames, messages, and links."
            ),
            GuideTip(
                title = "Talk to a trusted adult early",
                detail = "Scammers count on embarrassment and silence. Telling a parent, teacher, or counselor helps stop the problem fast."
            ),
        ),
        whatToDoIfTargeted = listOf(
            "You are NOT alone and it is NOT your fault—do not pay or send anything under threat.",
            "Do not delete the evidence; screenshot usernames, profiles, and messages.",
            "Tell a trusted parent, guardian, or teacher right away.",
            "Report abuse in the app AND report serious threats or harassment on cybercrime.gov.in (or call 1930 for financial extortion).",
        ),
    )

    fun byId(id: SafetyGuideId): SafetyGuide = when (id) {
        SafetyGuideId.UPI_BANK -> upiBankGuide
        SafetyGuideId.TRADING_CRYPTO -> tradingCryptoGuide
        SafetyGuideId.TEEN_SAFETY -> teenSafetyGuide
    }

    val all: List<SafetyGuide> = listOf(upiBankGuide, tradingCryptoGuide, teenSafetyGuide)
}
