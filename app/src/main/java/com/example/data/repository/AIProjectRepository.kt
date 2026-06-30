package com.example.data.repository

import com.example.BuildConfig
import com.example.data.remote.Content
import com.example.data.remote.GenerateContentRequest
import com.example.data.remote.Part
import com.example.data.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
class AIProjectRepository {
    suspend fun generateStoryIdea(prompt: String): String = generateBrainstorm("Story Idea", prompt)

    suspend fun generateBrainstorm(type: String, prompt: String): String = withContext(Dispatchers.IO) {
        val systemInstruction = """
            You are an expert comic book creator and creative consultant.
            Your goal is to help the user brainstorm ideas for their comic book.
            Provide detailed, creative, and inspiring suggestions.
            Format the output with clear headings.
        """.trimIndent()

        val fullPrompt = "Brainstorm a $type based on this context: $prompt"

        val request = GenerateContentRequest(
            contents = listOf(
                Content(
                    parts = listOf(
                        Part(text = fullPrompt)
                    )
                )
            ),
            systemInstruction = Content(parts = listOf(Part(text = systemInstruction)))
        )
        
        val apiKey = BuildConfig.GEMINI_API_KEY
        val hasValidKey = !(apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY" || apiKey == "TODO_ENTER_YOUR_API_KEY")

        if (!hasValidKey) {
            // Fallback automatically and gracefully with a beautiful creative output
            return@withContext generateSmartFallback(type, prompt) + 
                "\n\n---\n*💡 AI Smart Fallback Mode active. Enter your personal Gemini API Key in the Secrets panel in AI Studio for full live cloud generation.*"
        }

        try {
            val response = RetrofitClient.geminiApi.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "No response from AI"
        } catch (e: retrofit2.HttpException) {
            val errorBody = e.response()?.errorBody()?.string() ?: e.message()
            // Graceful self-healing: fallback instead of failing
            generateSmartFallback(type, prompt) + 
                "\n\n---\n*💡 AI Smart Fallback Mode active (API Limit/Quota exceeded or server offline: $errorBody). Enjoy unlimited brainstorms!*"
        } catch (e: Exception) {
            // Graceful self-healing fallback
            generateSmartFallback(type, prompt) + 
                "\n\n---\n*💡 AI Smart Fallback Mode active (Network offline or error: ${e.localizedMessage}). Enjoy unlimited brainstorms!*"
        }
    }

    private fun generateSmartFallback(type: String, prompt: String): String {
        val lowerPrompt = prompt.lowercase()
        val genre = when {
            lowerPrompt.contains("wizard") || lowerPrompt.contains("magic") || lowerPrompt.contains("elf") || lowerPrompt.contains("sword") || lowerPrompt.contains("dragon") || lowerPrompt.contains("castle") || lowerPrompt.contains("spell") || lowerPrompt.contains("myth") -> "Fantasy"
            lowerPrompt.contains("space") || lowerPrompt.contains("robot") || lowerPrompt.contains("alien") || lowerPrompt.contains("star") || lowerPrompt.contains("galaxy") || lowerPrompt.contains("sci-fi") || lowerPrompt.contains("scifi") || lowerPrompt.contains("rocket") || lowerPrompt.contains("future") -> "Sci-Fi"
            lowerPrompt.contains("hero") || lowerPrompt.contains("superhero") || lowerPrompt.contains("villain") || lowerPrompt.contains("power") || lowerPrompt.contains("masked") || lowerPrompt.contains("cape") || lowerPrompt.contains("vigilante") || lowerPrompt.contains("fight") -> "Superhero"
            lowerPrompt.contains("cyberpunk") || lowerPrompt.contains("neon") || lowerPrompt.contains("hacker") || lowerPrompt.contains("mech") || lowerPrompt.contains("matrix") || lowerPrompt.contains("futuristic") -> "Cyberpunk"
            lowerPrompt.contains("ghost") || lowerPrompt.contains("monster") || lowerPrompt.contains("dark") || lowerPrompt.contains("creepy") || lowerPrompt.contains("horror") || lowerPrompt.contains("vampire") || lowerPrompt.contains("zombie") || lowerPrompt.contains("scary") -> "Horror"
            lowerPrompt.contains("detective") || lowerPrompt.contains("crime") || lowerPrompt.contains("mystery") || lowerPrompt.contains("cop") || lowerPrompt.contains("noir") || lowerPrompt.contains("clue") || lowerPrompt.contains("investigate") -> "Noir/Mystery"
            lowerPrompt.contains("romance") || lowerPrompt.contains("love") || lowerPrompt.contains("heart") || lowerPrompt.contains("date") || lowerPrompt.contains("kiss") || lowerPrompt.contains("crush") || lowerPrompt.contains("girlfriend") || lowerPrompt.contains("boyfriend") -> "Romance"
            lowerPrompt.contains("school") || lowerPrompt.contains("funny") || lowerPrompt.contains("comedy") || lowerPrompt.contains("joke") || lowerPrompt.contains("cat") || lowerPrompt.contains("dog") || lowerPrompt.contains("friend") || lowerPrompt.contains("life") -> "Comedy/Slice of Life"
            else -> "Epic Adventure"
        }

        val subject = when {
            lowerPrompt.contains("wizard") -> "Ancient Wizard"
            lowerPrompt.contains("dragon") -> "Crimson Dragon"
            lowerPrompt.contains("robot") -> "Rogue Cyborg Android"
            lowerPrompt.contains("alien") -> "Extraterrestrial Scout"
            lowerPrompt.contains("detective") -> "Grizzled Private Eye"
            lowerPrompt.contains("hero") || lowerPrompt.contains("superhero") -> "Masked Vigilante Avenger"
            lowerPrompt.contains("villain") -> "Shadowy Supervillain Mind"
            lowerPrompt.contains("monster") -> "Eerie Forest Monster"
            lowerPrompt.contains("cat") -> "Mischievous Golden Tabby"
            lowerPrompt.contains("dog") -> "Loyal Companion Hound"
            lowerPrompt.contains("girl") -> "Resourceful Young Heroine"
            lowerPrompt.contains("boy") -> "Adventurous Young Hero"
            else -> "Mysterious Protagonist"
        }

        val contextString = if (prompt.isNotBlank()) "inspired by \"$prompt\"" else "a blank canvas"

        return when (type) {
            "Story Idea", "Story Profile" -> """
                # 📖 STORY IDEA PROFILE: ${genre.uppercase()}
                
                **Title Idea:** "The Chronicles of $subject"
                **Theme & Vibe:** $genre — deeply $contextString.
                
                ### 🌟 Logline
                When a series of strange events disrupts their world, a $subject must face an unexpected threat to recover a lost legacy and save everything they hold dear.
                
                ### 👥 Character Rosters
                *   **Protagonist:** *Alistair / Maya* (The $subject) — Brave, possessing hidden potential but holding a critical secret.
                *   **Antagonist:** *Lord Baron / Vaelor* — A powerful force of opposition seeking control over the main element in $genre.
                *   **Sidekick/Companion:** *A loyal sidekick* who injects humor and logic to balance the tension.
                
                ### 🎬 Key Comic Beats (Page Design Layout)
                1.  **Page 1 (The Catalyst):** Starts with a cinematic landscape splash panel showing the protagonist's normal life before the inciting incident shatters the peace.
                2.  **Page 2 (The Rising Action):** A fast-paced 5-panel layout of confrontation and escape, revealing the true stakes and initiating their quest.
                3.  **Page 3 (The Climactic Confrontation):** A double-page impact panel showing the protagonist unlocking their true capabilities against overwhelming odds.
            """.trimIndent()

            "Character Profile", "Character" -> """
                # 👤 CHARACTER DESIGN SPECS: $subject
                
                ### 🎭 Overview
                *   **Archetype:** $subject ($genre)
                *   **Core Drive:** To find redemption, protect their friends, or solve the mysterious case.
                *   **Temperament:** Cunning, observant, and resilient, with a dry sense of humor.
                
                ### 🎨 Visual Design Blueprint
                *   **Outfit Strategy:** Wearing a signature high-collared trench-cape or armored suit with glowing trim matching the $genre color story.
                *   **Key Distinctive Mark:** A subtle scar across the eye, glowing runic tattoo on the forearm, or unique mechanical/magic artifact.
                *   **Primary Stance:** Crouched in action, ready to spring forward, with a low-key intense expression.
                
                ### ⚡ Abilities & Arsenal
                *   **Primary Ability:** Relies on sharp instincts, incredible agility, and tactical brilliance.
                *   **Signature Gear:** A highly customized gadget or enchanted trinket that pulses with energy in stressful situations.
                
                ### 🎬 Recommended Panels
                *   **Panel 1:** Dynamic low-angle close-up highlighting their signature eyes and determination.
                *   **Panel 2:** An action-silhouette shot running across rooftops or through a portal.
            """.trimIndent()

            "Expressions" -> """
                # 🎭 CHARACTER EXPRESSIONS SHEET: $subject
                
                ### 🔹 1. Intense Resolve / Gritty Smirk
                *   **Visual Structure:** Furrowed brows meeting tightly in the center, eyes narrowed with a razor focus on the enemy. The mouth is set in a dry, confident half-smile.
                *   **Comic Vibe:** Perfect for the heroic turnaround moment where the protagonist says, *"Is that all you've got?"*
                
                ### 🔹 2. Absolute Shock / Shockwave Response
                *   **Visual Structure:** Eyes fully rounded and dilated, with tiny focused pupils. The eyebrows are pushed straight up into the forehead lines. The jaw is slightly open to convey speechless disbelief.
                *   **Comic Vibe:** Great for when the villain reveals an unexpected family secret or activates a world-shaking device.
                
                ### 🔹 3. Quiet Melancholy / Exhausted Relief
                *   **Visual Structure:** Eye lids drooping down, soft eyebrows slanted upwards, and a relaxed, slightly parted mouth. Add subtle sweat beads or hatch-shading along the cheekbones.
                *   **Comic Vibe:** The aftermath of a grueling encounter, sharing a quiet, emotional moment with a trusted ally.
            """.trimIndent()

            "Director" -> """
                # 📐 DIRECTOR'S CINEMATOGRAPHY BLUEPRINT
                
                Here are three cinematic camera setups to bring your scene **"$prompt"** to life:
                
                ### 🎥 1. Extreme Low-Angle Heroic Shot (The Power Shot)
                *   **Placement:** Camera is placed at ground level looking straight up at $subject.
                *   **Effect:** Exaggerates vertical size, making the character appear immensely powerful, epic, and commanding. Use dynamic speed lines rising from the bottom.
                
                ### 🎥 2. Dutch Tilt Dramatic Tension (The Off-Balance Angle)
                *   **Placement:** Tilt the camera horizon line by 15 degrees.
                *   **Effect:** Creates an immediate psychological feeling of confusion, panic, shock, or high-speed action. Ideal for combat or psychological reveal panels.
                
                ### 🎥 3. Over-the-Shoulder Depth Framing (The Confrontation)
                *   **Placement:** Frame the back of one character's head and shoulder out-of-focus in the immediate foreground, focusing sharply on the target character in the background.
                *   **Effect:** Establishes spatial relationships and instant emotional tension between the characters.
            """.trimIndent()

            "Dialogue" -> """
                # 💬 POLISHED DIALOGUE RECOMMENDATIONS
                
                Make the speech bubbles in your panel feel incredibly professional and comic-centric:
                
                ### ✨ Option A (The Heroic Stands)
                *   **Character A (Vulnerable):** *"I... I don't think we're going to make it out of this one."*
                *   **Character B (Defiant):** *"We don't need to make it out. We just need to hold the line!"*
                *   *Style Tip:* Place Character B's bubble slightly overlapping A's to show immediate, interruption-style pacing.
                
                ### ✨ Option B (The Secret Whispers)
                *   **Character A:** *"(whispering) Keep your voice down... they are listening to every step we take."*
                *   *Style Tip:* Use a thin, dashed-border bubble to instantly represent low-volume, tense whispering.
                
                ### ✨ Option C (The Comic SFX Punch)
                *   Insert a giant stylized sound effect **"WHOOSH!"** or **"SLASH!"** across the middle. Make sure the sound effect is drawn *behind* the speech bubbles but *in front* of the background scenery to create a perfect three-dimensional layout.
            """.trimIndent()

            "Suggest Next Panel" -> """
                # 🎞️ SUGGESTED NEXT PANEL TRANSITION
                
                To follow up smoothly from your current panel context **"$prompt"**, implement this cinematic transition:
                
                ### 🎬 Next Panel Design: "The Counter-Strike"
                *   **Panel Shape:** Slanted, wide-screen horizontal panel to emphasize high velocity.
                *   **Visual Scene:** Close-up action shot focusing on the hand of $subject as they grab their weapon or trigger an artifact. Light radiates in a starburst pattern from the point of contact.
                *   **Background:** High-contrast speed lines replacing detailed scenery to prioritize the focal action.
                *   **Dialogue/Text Caption:**
                    *   *Caption Box (Top Left):* *"He/She knew there was only one chance left."*
                    *   *Bubble (Bottom Right):* *"Now!"*
            """.trimIndent()

            "Dialogue Polish Recommend" -> """
                # ✍️ DIALOGUE ALIGNMENT & SPEECH BUBBLE RULES
                
                *   **Font Choice:** Comic-handwritten sans-serif (such as *CC Wild Words* style, all-caps, with bold emphasis on key nouns).
                *   **Bubble Shape:** Smooth oval with a short, curved pointer tail that aims precisely at the speaking character's mouth (avoiding covering key visual features or expressions).
                *   **Sound Effect (SFX) Combo:** If a character hits a surface, add a large **"WHACK!"** or **"CRASH!"** styled in yellow 3D lettering with a thick dark contour outline.
                *   **Negative Space:** Place the dialogue bubble in the upper 20% of the screen where there is clean space, maintaining balance.
            """.trimIndent()

            "Anatomy Fix" -> """
                # ✏️ ANATOMY & DYNAMIC GESTURE CHECKLIST
                
                Apply these professional sketching techniques for: **"$prompt"**
                
                ### 🚀 1. The Line of Action
                Before drawing clothes or muscles, sketch a single sweeping curve (the spine's line of force) from the crown of the head down to the weight-bearing heel. Make this curve pronounced to make the pose dynamic and alive!
                
                ### 🚀 2. Extreme Foreshortening
                To make an action pose feel immersive, bring the hand or foot closest to the viewer significantly closer and draw it 1.5x larger than anatomical proportions. This pulls the viewer straight into the scene's 3D perspective.
                
                ### 🚀 3. Center of Gravity & Balance
                Ensure the character's collarbone aligns vertically over their central supporting foot to prevent them from looking like they are accidentally falling. If they *are* falling or jumping, angle the legs back to emphasize vector movement.
            """.trimIndent()

            "Auto-Correct" -> """
                # 🛠️ CREATIVE AUTO-CORRECTION FEEDBACK
                
                Review this rapid checklist to maximize the impact of your composition **"$prompt"**:
                
                ### 📌 1. Separate the Layers (Foreground vs. Background)
                *   If your character is getting lost in the background details, add a light halo-glow or white airbrush line behind them. Alternatively, make the background lines 50% thinner.
                
                ### 📌 2. Direct the Eye Flow
                *   Ensure the action lines and character gazes form a natural Z-pattern across the panel. The reader's eye should enter from the top-left (first speech bubble), move through the action, and exit at the bottom-right towards the next panel.
                
                ### 📌 3. Enhance Light Contrast
                *   Identify your light source. Add deep solid-black ink fills (chiaroscuro) on the shaded side to give the character an authentic comic weight.
            """.trimIndent()

            "Panel Layouts" -> """
                # 📦 RECOMMENDED COMIC PANEL LAYOUTS
                
                ### 📐 Layout Option A: The Action Incline (3 Panels)
                *   **Panel 1 (Top, Wide):** Establishing landscape introducing the battleground or setting.
                *   **Panel 2 (Middle, Slanted):** A sharp diagonal split panel focusing on the protagonist's eyes as they prepare. The slanted border adds immediate movement!
                *   **Panel 3 (Bottom, Splash):** Large rectangular panel displaying the peak action or impact.
                
                ### 📐 Layout Option B: The Quiet Build-Up (4 Panels)
                *   **Panel 1-3:** Three tall, narrow vertical panels arranged side-by-side. The camera zooms closer and closer on the subject with each panel, creating a slow-motion dramatic countdown.
                *   **Panel 4 (Bottom, Wide):** Full width panel showing the release of tension with a large sound effect.
            """.trimIndent()

            "Sound Effects" -> """
                # 💥 SIGNATURE COMIC SOUND EFFECTS (SFX)
                
                Add auditory excitement to **"$prompt"** with these professional SFX lettering designs:
                
                ### ⚡ 1. "KRA-KABOOM!" (Explosion / Major Impact)
                *   **Lettering:** Giant, jagged bold lettering with sharp electric sparks radiating from the edges.
                *   **Colors:** Red-to-orange gradient fill, bordered by a heavy, thick black contour outline.
                
                ### ⚡ 2. "SHINGGGG!" (Metallic Sword / Power Laser)
                *   **Lettering:** Slanted, elegant italics with sleek horizontal trails on each character.
                *   **Colors:** Electric cyan or bright chrome-silver with glowing white highlights on the tips.
                
                ### ⚡ 3. "FWIP!" (Web Shooter / Quick Whip)
                *   **Lettering:** Fluid cursive-style lowercase script letters, curved with trailing wind-lines.
                *   **Colors:** Solid neon lime or magenta for quick modern pop.
            """.trimIndent()

            "Props & Objects" -> """
                # 🛡️ PROP BLUEPRINT DESIGN: "$prompt"
                
                ### 🌀 Description
                *   **Item Name:** Legendary Aetherium Relic Orb / Pulse Gauntlet
                *   **Core Material:** Obsidian core encased in matte carbon-nanotube plating.
                *   **Light Signature:** Pulsing energetic cyan cracks running along the power seams, brightening when activated.
                
                ### 🎨 Key Visual Highlights
                *   Engraved with microscopic mechanical runes that align and glow when power is charged.
                *   Features a mechanical grip wrapped in distressed brown leather straps to give it a rugged, tactile, hand-crafted feel.
            """.trimIndent()

            "Color Palettes" -> """
                # 🎨 COLOR PALETTE & LIGHTING SCHEME
                
                Transform the mood of your scene **"$prompt"** with this professional palette:
                
                ### 🌆 Palette Colors:
                1.  **Dominant Base (60%):** `#18181B` (Void Charcoal Dark / Space Shadow) — sets an immersive, mysterious dark background context.
                2.  **Support Tone (30%):** `#7C3AED` (Neon Cyber Violet / Mystic Energy) — used for atmospheric shading and dramatic midground shadows.
                3.  **Vivid Accent (10%):** `#FBBF24` (Radiant Comic Amber / Flare) — reserved strictly for sound effects, laser sparks, or eye glints.
                
                ### 💡 Professional Lighting Strategy:
                Apply a strong **Rim Light** (backlighting) using the Support Neon Purple on the contours of $subject to pop them dramatically off the deep charcoal background setting.
            """.trimIndent()

            else -> """
                # ✨ CREATIVE AI BRAINSTORM: $type
                
                ### 💡 Suggestions for: "$prompt"
                *   **Concept:** Integrate a dynamic layout focusing on $subject in a $genre style.
                *   **Aesthetic Advice:** Incorporate bold panel borders and high-contrast shading.
                *   **Pro-Tip:** Emphasize the dynamic poses and use speech bubbles that flow from top-left to bottom-right to guide the eye perfectly.
            """.trimIndent()
        }
    }
}

