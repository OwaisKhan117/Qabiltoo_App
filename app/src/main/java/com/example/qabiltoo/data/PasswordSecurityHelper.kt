package com.example.qabiltoo.data

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class PasswordStrength(
    val score: Int,
    val label: String,
    val progress: Float,
    val hasMinLength: Boolean,
    val hasUpper: Boolean,
    val hasLower: Boolean,
    val hasDigit: Boolean,
    val hasSymbol: Boolean,
)

data class HashedPasswordPayload(
    val encodedHash: String,
    val algorithm: String = ALGORITHM,
) {
    companion object {
        const val ALGORITHM = "PBKDF2WithHmacSHA256"
    }
}

/**
 * Cryptographic password generation, strength scoring, and salted PBKDF2-HMAC-SHA256 hashing.
 * Plaintext passwords are never stored, logged, or emailed.
 */
object PasswordSecurityHelper {
    private const val UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val LOWER = "abcdefghijkmnopqrstuvwxyz"
    private const val DIGITS = "23456789"
    private const val SYMBOLS = "!@#\$%^&*()-_=+[]{}?"
    private const val ALL_CHARS = UPPER + LOWER + DIGITS + SYMBOLS

    private const val PBKDF2_ITERATIONS = 120_000
    private const val SALT_BYTES = 16
    private const val KEY_BITS = 256
    private const val HASH_PREFIX = "\$pbkdf2-sha256\$"

    private val secureRandom = SecureRandom()

    fun generateSecurePassword(length: Int = 16): String {
        val targetLength = length.coerceAtLeast(16)
        val chars = CharArray(targetLength)
        chars[0] = UPPER[secureRandom.nextInt(UPPER.length)]
        chars[1] = LOWER[secureRandom.nextInt(LOWER.length)]
        chars[2] = DIGITS[secureRandom.nextInt(DIGITS.length)]
        chars[3] = SYMBOLS[secureRandom.nextInt(SYMBOLS.length)]
        for (i in 4 until targetLength) {
            chars[i] = ALL_CHARS[secureRandom.nextInt(ALL_CHARS.length)]
        }
        // Fisher-Yates shuffle using SecureRandom
        for (i in targetLength - 1 downTo 1) {
            val j = secureRandom.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        return String(chars)
    }

    fun evaluatePasswordStrength(password: String): PasswordStrength {
        val hasMinLength = password.length >= 12
        val hasUpper = password.any { it.isUpperCase() }
        val hasLower = password.any { it.isLowerCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSymbol = password.any { !it.isLetterOrDigit() }

        val criteriaCount = listOf(hasMinLength, hasUpper, hasLower, hasDigit, hasSymbol).count { it }
        val score = when {
            password.isEmpty() -> 0
            password.length < 8 || criteriaCount <= 1 -> 1
            criteriaCount == 2 || (criteriaCount == 3 && !hasMinLength) -> 2
            criteriaCount in 3..4 -> 3
            else -> 4
        }
        val label = when (score) {
            0 -> "Enter a password"
            1 -> "Weak"
            2 -> "Fair"
            3 -> "Strong"
            else -> "Very Strong"
        }
        return PasswordStrength(
            score = score,
            label = label,
            progress = score / 4f,
            hasMinLength = hasMinLength,
            hasUpper = hasUpper,
            hasLower = hasLower,
            hasDigit = hasDigit,
            hasSymbol = hasSymbol,
        )
    }

    fun hashPassword(password: String): HashedPasswordPayload {
        require(password.length >= 8) { "Password must be at least 8 characters." }
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val derived = pbkdf2(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val encoded = "$HASH_PREFIX$PBKDF2_ITERATIONS\$${salt.toHex()}\$${derived.toHex()}"
        return HashedPasswordPayload(encodedHash = encoded)
    }

    fun verifyPassword(password: String, encodedHash: String): Boolean {
        if (!encodedHash.startsWith(HASH_PREFIX)) return false
        val parts = encodedHash.removePrefix(HASH_PREFIX).split('$')
        if (parts.size != 3) return false
        val iterations = parts[0].toIntOrNull() ?: return false
        val salt = parts[1].hexToBytesOrNull() ?: return false
        val expected = parts[2].hexToBytesOrNull() ?: return false
        val actual = pbkdf2(password.toCharArray(), salt, iterations, expected.size * 8)
        return MessageDigest.isEqual(expected, actual)
    }

    private fun pbkdf2(
        passwordChars: CharArray,
        salt: ByteArray,
        iterations: Int,
        keyBits: Int,
    ): ByteArray {
        val spec = PBEKeySpec(passwordChars, salt, iterations, keyBits)
        return try {
            SecretKeyFactory.getInstance(HashedPasswordPayload.ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytesOrNull(): ByteArray? {
        if (length % 2 != 0) return null
        return try {
            ByteArray(length / 2) { idx ->
                substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
            }
        } catch (_: NumberFormatException) {
            null
        }
    }
}

data class PasswordAttemptStatus(
    val allowed: Boolean,
    val attemptsUsed: Int,
    val remainingAttempts: Int,
    val lockedOutRemainingMs: Long,
    val errorMessage: String? = null,
)

/**
 * Rate limiter and 5-attempt lockout protection for password authentication.
 */
class PasswordAttemptLimiter(
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
) {
    private data class AttemptBucket(
        var failedCount: Int = 0,
        var firstAttemptAtMs: Long = 0L,
        var lockedUntilMs: Long = 0L,
    )

    private val lock = Any()
    private val buckets = HashMap<String, AttemptBucket>()

    fun normalizeKey(identifier: String): String =
        identifier.trim().lowercase().replace(" ", "")

    fun canAttempt(identifier: String): PasswordAttemptStatus = synchronized(lock) {
        val key = normalizeKey(identifier)
        if (key.isEmpty()) {
            return PasswordAttemptStatus(
                allowed = false,
                attemptsUsed = 0,
                remainingAttempts = MAX_FAILED_ATTEMPTS,
                lockedOutRemainingMs = 0L,
                errorMessage = "Please enter your email address or mobile number.",
            )
        }
        val now = timeProvider()
        val bucket = buckets[key] ?: return PasswordAttemptStatus(
            allowed = true,
            attemptsUsed = 0,
            remainingAttempts = MAX_FAILED_ATTEMPTS,
            lockedOutRemainingMs = 0L,
        )
        if (bucket.lockedUntilMs > now) {
            val remMs = bucket.lockedUntilMs - now
            val mins = ((remMs + 59_999L) / 60_000L).coerceAtLeast(1L)
            return PasswordAttemptStatus(
                allowed = false,
                attemptsUsed = bucket.failedCount,
                remainingAttempts = 0,
                lockedOutRemainingMs = remMs,
                errorMessage = "Account temporarily locked after $MAX_FAILED_ATTEMPTS failed password attempts. Try again in $mins minute(s) or use Forgot Password.",
            )
        }
        if (bucket.lockedUntilMs > 0L && now >= bucket.lockedUntilMs) {
            buckets.remove(key)
            return PasswordAttemptStatus(
                allowed = true,
                attemptsUsed = 0,
                remainingAttempts = MAX_FAILED_ATTEMPTS,
                lockedOutRemainingMs = 0L,
            )
        }
        if (now - bucket.firstAttemptAtMs > ATTEMPT_WINDOW_MS) {
            buckets.remove(key)
            return PasswordAttemptStatus(
                allowed = true,
                attemptsUsed = 0,
                remainingAttempts = MAX_FAILED_ATTEMPTS,
                lockedOutRemainingMs = 0L,
            )
        }
        val rem = (MAX_FAILED_ATTEMPTS - bucket.failedCount).coerceAtLeast(0)
        return PasswordAttemptStatus(
            allowed = rem > 0,
            attemptsUsed = bucket.failedCount,
            remainingAttempts = rem,
            lockedOutRemainingMs = 0L,
        )
    }

    fun recordFailure(identifier: String): PasswordAttemptStatus = synchronized(lock) {
        val key = normalizeKey(identifier)
        val now = timeProvider()
        val bucket = buckets.getOrPut(key) { AttemptBucket(firstAttemptAtMs = now) }
        if (now - bucket.firstAttemptAtMs > ATTEMPT_WINDOW_MS) {
            bucket.failedCount = 0
            bucket.firstAttemptAtMs = now
            bucket.lockedUntilMs = 0L
        }
        bucket.failedCount += 1
        if (bucket.failedCount >= MAX_FAILED_ATTEMPTS) {
            bucket.lockedUntilMs = now + LOCKOUT_DURATION_MS
            return PasswordAttemptStatus(
                allowed = false,
                attemptsUsed = bucket.failedCount,
                remainingAttempts = 0,
                lockedOutRemainingMs = LOCKOUT_DURATION_MS,
                errorMessage = "Too many failed attempts ($MAX_FAILED_ATTEMPTS/$MAX_FAILED_ATTEMPTS). Locked for 15 minutes — use Forgot Password or try later.",
            )
        }
        val rem = MAX_FAILED_ATTEMPTS - bucket.failedCount
        return PasswordAttemptStatus(
            allowed = true,
            attemptsUsed = bucket.failedCount,
            remainingAttempts = rem,
            lockedOutRemainingMs = 0L,
            errorMessage = "Incorrect password. $rem attempt(s) remaining before temporary lockout.",
        )
    }

    fun reset(identifier: String) {
        synchronized(lock) {
            buckets.remove(normalizeKey(identifier))
        }
    }

    fun clearAll() = synchronized(lock) {
        buckets.clear()
    }

    companion object {
        const val MAX_FAILED_ATTEMPTS = 5
        const val ATTEMPT_WINDOW_MS = 15 * 60 * 1000L
        const val LOCKOUT_DURATION_MS = 15 * 60 * 1000L
        val shared = PasswordAttemptLimiter()
    }
}

data class ValidationOutcome<T>(
    val isValid: Boolean,
    val value: T? = null,
    val error: String? = null,
)

/**
 * Schema-aligned input validator (equivalent to Zod schemas) for auth, onboarding, and profile mutations.
 */
object AuthInputValidator {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    sealed interface ParsedIdentifier {
        data class Email(val email: String) : ParsedIdentifier
        data class Mobile(val countryCode: String, val digits: String, val e164: String) : ParsedIdentifier
    }

    fun validateIdentifier(rawIdentifier: String, defaultCountryCode: String = "+91"): ValidationOutcome<ParsedIdentifier> {
        val trimmed = rawIdentifier.trim()
        if (trimmed.isEmpty()) {
            return ValidationOutcome(false, error = "Enter your email address or mobile number.")
        }
        if (trimmed.contains("@")) {
            return if (EMAIL_REGEX.matches(trimmed) && trimmed.length <= 160) {
                ValidationOutcome(true, ParsedIdentifier.Email(trimmed.lowercase()))
            } else {
                ValidationOutcome(false, error = "Enter a valid email address.")
            }
        }
        val (dialCode, localDigits) = com.example.qabiltoo.WorldLocationData.splitInternationalPhone(
            trimmed,
            defaultCountryCode,
        )
        val phoneCheck = PhoneAuthHelper.validatePhoneNumber(dialCode, localDigits)
        return if (phoneCheck.isValid) {
            ValidationOutcome(
                true,
                ParsedIdentifier.Mobile(dialCode, localDigits, phoneCheck.e164),
            )
        } else {
            ValidationOutcome(false, error = phoneCheck.errorMessage ?: "Enter a valid mobile number or email.")
        }
    }

    fun validatePassword(password: String): ValidationOutcome<String> {
        if (password.length < 8) {
            return ValidationOutcome(false, error = "Password must be at least 8 characters.")
        }
        if (password.length > 128) {
            return ValidationOutcome(false, error = "Password must be at most 128 characters.")
        }
        val hasLetter = password.any { it.isLetter() }
        val hasDigit = password.any { it.isDigit() }
        if (!hasLetter || !hasDigit) {
            return ValidationOutcome(false, error = "Password must include at least one letter and one number.")
        }
        return ValidationOutcome(true, value = password)
    }

    fun validatePasswordMatch(
        password: String,
        confirmPassword: String,
    ): ValidationOutcome<Unit> {
        return when {
            confirmPassword.isEmpty() ->
                ValidationOutcome(false, error = "Please confirm your password.")
            password != confirmPassword ->
                ValidationOutcome(false, error = "Passwords do not match")
            else ->
                ValidationOutcome(true, value = Unit)
        }
    }

    fun validatePasswordWithConfirmation(
        password: String,
        confirmPassword: String,
    ): ValidationOutcome<String> {
        val baseCheck = validatePassword(password)
        if (!baseCheck.isValid) return baseCheck
        val matchCheck = validatePasswordMatch(password, confirmPassword)
        if (!matchCheck.isValid) {
            return ValidationOutcome(false, error = matchCheck.error)
        }
        return ValidationOutcome(true, value = password)
    }

    fun validateGuardianFields(
        createdBy: com.example.qabiltoo.ProfileCreatedBy,
        guardianName: String,
        guardianRelation: String,
    ): ValidationOutcome<Unit> {
        if (!createdBy.isFamilyManaged) return ValidationOutcome(true, Unit)
        if (guardianName.trim().length < 2) {
            return ValidationOutcome(false, error = "Please enter the parent or guardian's name.")
        }
        if (guardianRelation.trim().length < 2) {
            return ValidationOutcome(false, error = "Please select or enter the guardian's relation.")
        }
        return ValidationOutcome(true, Unit)
    }

    fun validateGenderSelection(gender: com.example.qabiltoo.ProfileGender?): ValidationOutcome<com.example.qabiltoo.ProfileGender> {
        return if (gender == null) {
            ValidationOutcome(false, error = "Please select Bride (Female) or Groom (Male) to continue.")
        } else {
            ValidationOutcome(true, gender)
        }
    }

    fun validateLocationAndMotherTongue(
        state: String,
        country: String,
        city: String,
        motherTongue: String,
    ): ValidationOutcome<Unit> {
        if (state.trim().length < 2) {
            return ValidationOutcome(false, error = "Please choose your Region / State.")
        }
        if (com.example.qabiltoo.WorldLocationData.isOutsideIndiaState(state) &&
            (country.trim().length < 2 || country.equals("India", ignoreCase = true))
        ) {
            return ValidationOutcome(false, error = "Please select your country of residence outside India.")
        }
        if (city.trim().length < 2) {
            return ValidationOutcome(false, error = "Please choose or enter a city.")
        }
        if (motherTongue.trim().isEmpty()) {
            return ValidationOutcome(false, error = "Please choose your Mother Tongue.")
        }
        return ValidationOutcome(true, Unit)
    }
}

/**
 * Device-local salted hash registry keyed by normalized email/phone identifier.
 * Stores ONLY salted PBKDF2-SHA256 hashes (never plaintext) so identifier + password checks
 * and 5-attempt lockouts work cleanly before minting a Google/OTP Firebase Auth session.
 */
object LocalPasswordVault {
    private const val PREFS_NAME = "qabiltoo_password_vault"
    private const val KEY_HASH_PREFIX = "hash_"

    fun saveEncodedHash(context: android.content.Context, identifier: String, encodedHash: String) {
        val key = KEY_HASH_PREFIX + normalizeIdentifier(identifier)
        if (key == KEY_HASH_PREFIX || !encodedHash.startsWith("\$pbkdf2-sha256\$")) return
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
            .edit()
            .putString(key, encodedHash)
            .apply()
    }

    fun getEncodedHash(context: android.content.Context, identifier: String): String? {
        val key = KEY_HASH_PREFIX + normalizeIdentifier(identifier)
        if (key == KEY_HASH_PREFIX) return null
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
            .getString(key, null)
    }

    fun verify(context: android.content.Context, identifier: String, rawPassword: String): Boolean? {
        val storedHash = getEncodedHash(context, identifier) ?: return null
        return PasswordSecurityHelper.verifyPassword(rawPassword, storedHash)
    }

    private fun normalizeIdentifier(identifier: String): String =
        identifier.trim().lowercase().replace(" ", "")
}


