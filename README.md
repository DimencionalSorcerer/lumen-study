# Lumen

App Android de estudio personal que combina **flashcards con repetición espaciada** y el **método Feynman**. Funciona sin internet.

## Capturas

| Inicio | Repaso | Feynman |
|:---:|:---:|:---:|
| <img src="capturas/inicio.jpg" width="240" alt="Pantalla de inicio"> | <img src="capturas/repaso.jpg" width="240" alt="Pantalla de repaso"> | <img src="capturas/feynman.jpg" width="240" alt="Técnica Feynman"> |

## Funciones

- **Repaso:** tarjetas en 3 cajas (diaria, cada 3 días y semanal), con botones o gestos de deslizar y opción de deshacer.
- **Feynman:** explicas un tema con tus palabras, lo comparas con tus puntos clave y lo que faltó se convierte en flashcard.
- **Organización:** mazos, materias y períodos académicos, con archivo.
- **Progreso:** historial de repasos y estadísticas.
- **Importación rápida:** pega líneas como `Pregunta | Respuesta`.
- **Respaldo:** exporta e importa tus datos en JSON.

La app no corrige tus explicaciones: la autoevaluación la haces tú.

## Tecnologías

- Kotlin y Jetpack Compose
- Room (base de datos local)
- Arquitectura MVVM

## Cómo ejecutarla

1. Clona el repositorio.
2. Ábrelo en Android Studio y espera a que Gradle sincronice.
3. Conecta un teléfono Android con depuración USB, o usa un emulador, y pulsa **Run**.

## Privacidad

Los datos de estudio se guardan en el dispositivo. La app no usa servicios en la nube ni inicio de sesión.

## Sobre el proyecto

Proyecto personal creado con ayuda de IA en Google AI Studio. Definí las funciones y el diseño, y probé y pedí las correcciones.
