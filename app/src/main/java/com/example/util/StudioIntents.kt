package com.example.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri

object StudioIntents {
    const val STUDIO_WHATSAPP_NUMBER = "917874685075"
    const val STUDIO_PHONE_E164 = "+917874685075"
    const val STUDIO_PHONE_DISPLAY = "+91 78746 85075"

    fun openWhatsAppWithMessage(context: Context, message: String): Boolean {
        val encoded = Uri.encode(message)
        val uri = Uri.parse("https://wa.me/$STUDIO_WHATSAPP_NUMBER?text=$encoded")
        return launchViewUri(context, uri)
    }

    fun openWhatsAppDirect(context: Context): Boolean {
        val uri = Uri.parse("https://wa.me/$STUDIO_WHATSAPP_NUMBER")
        return launchViewUri(context, uri)
    }

    fun dialStudio(context: Context): Boolean = dialPhoneNumber(context, STUDIO_PHONE_E164)

    fun dialPhoneNumber(context: Context, phoneNumber: String): Boolean {
        val cleaned = phoneNumber.trim()
        if (cleaned.isEmpty()) return false
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun openWhatsAppToCustomer(context: Context, phoneNumber: String, message: String): Boolean {
        val digits = phoneNumber.filter { it.isDigit() }
        if (digits.length < 7) return false
        val normalized = if (digits.length == 10) "91$digits" else digits
        val encoded = Uri.encode(message)
        val uri = Uri.parse("https://wa.me/$normalized?text=$encoded")
        return launchViewUri(context, uri)
    }

    fun shareStudioContact(context: Context, isGujarati: Boolean): Boolean {
        val text = if (isGujarati) {
            "SONU PHOTOGRAPHY — તમારી યાદો, અમારી તસવીરો\n" +
                "Wedding · Pre-Wedding · Portrait · Cinematic Video\n" +
                "સંપર્ક / WhatsApp: $STUDIO_PHONE_DISPLAY\n" +
                "https://wa.me/$STUDIO_WHATSAPP_NUMBER"
        } else {
            "SONU PHOTOGRAPHY — Memories made beautiful\n" +
                "Wedding · Pre-Wedding · Portrait · Cinematic Video\n" +
                "Call / WhatsApp: $STUDIO_PHONE_DISPLAY\n" +
                "https://wa.me/$STUDIO_WHATSAPP_NUMBER"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "SONU PHOTOGRAPHY")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, "SONU PHOTOGRAPHY").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun copyPhoneNumber(context: Context): Boolean {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return false
        clipboard.setPrimaryClip(ClipData.newPlainText("Sonu Photography Phone", STUDIO_PHONE_DISPLAY))
        return true
    }

    private fun launchViewUri(context: Context, uri: Uri): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
