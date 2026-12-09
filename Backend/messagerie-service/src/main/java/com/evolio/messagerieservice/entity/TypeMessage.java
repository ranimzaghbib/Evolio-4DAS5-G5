package com.evolio.messagerieservice.entity;

public enum TypeMessage {
    TEXTE,      // Message texte simple
    VOCAL,      // Message audio (fichierUrl pointe vers MP3)
    FICHIER,    // Document PDF/DOCX/etc
    IMAGE       // Photo/image
}
