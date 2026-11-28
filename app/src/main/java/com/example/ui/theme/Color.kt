package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Palette nocturne DISCOVER (d'après la maquette)
// Fond bleu marine très sombre
val DiscoverBackground = Color(0xFF090D16)

// Surfaces à 2 niveaux
val DiscoverSurface = Color(0xFF111726)              // Niveau 1 : barres, cartes principales
val DiscoverSurfaceContainer = Color(0xFF182033)     // Niveau 2 : conteneurs internes, inputs, pastilles

// Liseré fin pour séparer les cartes et sections
val DiscoverBorder = Color(0xFF232D44)
val DiscoverBorderLight = Color(0xFF2E3B59)

// Accent unique : Lavande de la maquette (aucun doré ni jaune)
val DiscoverLavender = Color(0xFF8B7CF8)
val DiscoverLavenderLight = Color(0xFFB8AEFF)
val DiscoverLavenderContainer = Color(0xFF262148)
val DiscoverLavenderMuted = Color(0x338B7CF8)

// Textes accessibles
val DiscoverTextPrimary = Color(0xFFF6F8FC)          // Blanc cassé (> 17:1 sur fond)
val DiscoverTextSecondary = Color(0xFFA0ADC4)        // Contraste ≥ 4,5:1 (ici ~7.5:1)
val DiscoverTextMuted = Color(0xFF8190A8)            // Contraste ≥ 4,5:1 (ici ~5.2:1)

// Semantic Material 3 Mappings
val PrimaryLavender = DiscoverLavender
val OnPrimaryLavender = Color(0xFF090D16)
val PrimaryContainerLavender = DiscoverLavenderContainer
val OnPrimaryContainerLavender = DiscoverLavenderLight

val SurfaceDark = DiscoverSurface
val OnSurfaceDark = DiscoverTextPrimary
val SurfaceContainerDark = DiscoverSurfaceContainer
val OnSurfaceVariantDark = DiscoverTextSecondary

val BackgroundDark = DiscoverBackground
val OnBackgroundDark = DiscoverTextPrimary
val OutlineDark = DiscoverBorder
