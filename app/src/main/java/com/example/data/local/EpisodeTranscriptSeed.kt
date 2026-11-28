package com.example.data.local

import com.example.data.model.TranscriptSegment

object EpisodeTranscriptSeed {

    private val segments: List<TranscriptSegment> = listOf(
        // --- Episode 1: Pourquoi notre cerveau nous joue des tours ? (0..180s) ---
        TranscriptSegment(
            episodeId = 1L,
            startSeconds = 0,
            endSeconds = 15,
            text = "Bienvenue dans DISCOVER. Chaque seconde, votre cerveau reçoit des millions d'informations sensorielles et doit reconstruire votre réalité."
        ),
        TranscriptSegment(
            episodeId = 1L,
            startSeconds = 15,
            endSeconds = 32,
            text = "Prenons d'abord le biais de confirmation : notre esprit filtre inconsciemment les preuves pour ne retenir que ce qui valide nos croyances."
        ),
        TranscriptSegment(
            episodeId = 1L,
            startSeconds = 32,
            endSeconds = 48,
            text = "Comme l'ont montré Wason et Nickerson, nous cherchons moins la vérité objective que la cohérence rassurante de nos opinions."
        ),
        TranscriptSegment(
            episodeId = 1L,
            startSeconds = 48,
            endSeconds = 68,
            text = "Plus étonnant encore : l'effet McGurk. Lorsque vos yeux voient des lèvres prononcer « ga » pendant que vos oreilles entendent « ba », votre cerveau fusionne les deux signaux."
        ),
        TranscriptSegment(
            episodeId = 1L,
            startSeconds = 68,
            endSeconds = 90,
            text = "Résultat : vous avez la certitude absolue d'entendre « da ». La vision réécrit littéralement votre perception auditive en temps réel."
        ),
        TranscriptSegment(
            episodeId = 1L,
            startSeconds = 90,
            endSeconds = 115,
            text = "Daniel Kahneman explique ces raccourcis par deux systèmes : le Système 1, rapide, intuitif et automatique, qui gère l'urgence sans effort."
        ),
        TranscriptSegment(
            episodeId = 1L,
            startSeconds = 115,
            endSeconds = 140,
            text = "Face à lui, le Système 2 est lent, analytique et exigeant en énergie. Pour économiser nos ressources, le cerveau laisse souvent le Système 1 décider."
        ),
        TranscriptSegment(
            episodeId = 1L,
            startSeconds = 140,
            endSeconds = 162,
            text = "Heureusement, nos réseaux synaptiques restent plastiques toute la vie. Chaque prise de conscience recâble progressivement ces circuits."
        ),
        TranscriptSegment(
            episodeId = 1L,
            startSeconds = 162,
            endSeconds = 180,
            text = "Connaître nos illusions cognitives, c'est déjà reprendre la main sur notre attention et notre esprit critique."
        ),

        // --- Episode 2: Comment l'Univers a-t-il commencé ? (0..210s) ---
        TranscriptSegment(
            episodeId = 2L,
            startSeconds = 0,
            endSeconds = 20,
            text = "Remontons quatorze milliards d'années en arrière, à l'instant où le temps, l'espace et la matière n'existaient pas encore sous leur forme actuelle."
        ),
        TranscriptSegment(
            episodeId = 2L,
            startSeconds = 20,
            endSeconds = 40,
            text = "À dix puissance moins trente-deux seconde après l'origine, l'inflation cosmique propulse l'espace dans une expansion vertigineuse."
        ),
        TranscriptSegment(
            episodeId = 2L,
            startSeconds = 40,
            endSeconds = 60,
            text = "Selon la théorie d'Alan Guth, d'infimes fluctuations quantiques sont étirées à des échelles astronomiques, préparant la future trame des galaxies."
        ),
        TranscriptSegment(
            episodeId = 2L,
            startSeconds = 60,
            endSeconds = 88,
            text = "Trois cent quatre-vingt mille ans plus tard, la lumière s'échappe enfin : c'est le Fond Diffus Cosmologique, véritable photo de bébé de l'Univers."
        ),
        TranscriptSegment(
            episodeId = 2L,
            startSeconds = 88,
            endSeconds = 115,
            text = "Cartographié avec une précision inouïe par le satellite Planck, ce rayonnement fossile révèle des écarts thermiques d'un cent-millième de degré."
        ),
        TranscriptSegment(
            episodeId = 2L,
            startSeconds = 115,
            endSeconds = 140,
            text = "Dans les années 1920, Georges Lemaître et Edwin Hubble montrent que les galaxies s'éloignent : leur lumière rougit par décalage spectral."
        ),
        TranscriptSegment(
            episodeId = 2L,
            startSeconds = 140,
            endSeconds = 165,
            text = "Plus une galaxie est lointaine, plus elle fuit vite, preuve irréfutable que le tissu même de l'espace-temps continue de s'étirer."
        ),
        TranscriptSegment(
            episodeId = 2L,
            startSeconds = 165,
            endSeconds = 190,
            text = "Aujourd'hui, le télescope spatial James Webb sonde l'aube cosmique et observe les toutes premières protogalaxies nées peu après le Big Bang."
        ),
        TranscriptSegment(
            episodeId = 2L,
            startSeconds = 190,
            endSeconds = 210,
            text = "Chaque photon capté dans le noir du ciel est une lettre venue des origines mêmes de notre cosmos."
        ),

        // --- Episode 3: Qu'est-ce qui rend une vie heureuse ? (0..195s) ---
        TranscriptSegment(
            episodeId = 3L,
            startSeconds = 0,
            endSeconds = 22,
            text = "Depuis l'Antiquité, une même question traverse les siècles : le bonheur est-il une chance extérieure ou une discipline intérieure ?"
        ),
        TranscriptSegment(
            episodeId = 3L,
            startSeconds = 22,
            endSeconds = 45,
            text = "Pour Aristote, la réponse tient en un mot : l'Eudaimonia. Il ne s'agit pas d'un simple plaisir fugace, mais d'un accomplissement durable."
        ),
        TranscriptSegment(
            episodeId = 3L,
            startSeconds = 45,
            endSeconds = 68,
            text = "Vivre une vie bonne, c'est exercer ses vertus avec discernement et sagesse pratique tout au long de son existence."
        ),
        TranscriptSegment(
            episodeId = 3L,
            startSeconds = 68,
            endSeconds = 95,
            text = "Dans son jardin d'Athènes, Épicure propose une autre voie : trier nos désirs entre ceux qui sont naturels et nécessaires, et les désirs vains."
        ),
        TranscriptSegment(
            episodeId = 3L,
            startSeconds = 95,
            endSeconds = 120,
            text = "L'amitié fidèle, la simplicité et le dialogue philosophique suffisent alors à apaiser les tourments de l'âme."
        ),
        TranscriptSegment(
            episodeId = 3L,
            startSeconds = 120,
            endSeconds = 142,
            text = "Plus tard, l'empereur Marc Aurèle bâtit sa citadelle intérieure : distinguer ce qui dépend de nous de ce qui échappe à notre contrôle."
        ),
        TranscriptSegment(
            episodeId = 3L,
            startSeconds = 142,
            endSeconds = 160,
            text = "En acceptant les événements extérieurs tout en cultivant nos jugements, nous préservons une liberté intérieure inaltérable."
        ),
        TranscriptSegment(
            episodeId = 3L,
            startSeconds = 160,
            endSeconds = 195,
            text = "Enfin, le paradoxe hédoniste de Viktor Frankl nous rappelle que le bonheur ne se poursuit pas directement : il naît du sens que nous donnons à nos actes."
        ),

        // --- Episode 4: Les Mystères de la Bibliothèque d'Alexandrie (0..190s) ---
        TranscriptSegment(
            episodeId = 4L,
            startSeconds = 0,
            endSeconds = 20,
            text = "Imaginez une cité côtière où les navires du monde entier débarquent non seulement des épices, mais des manuscrits venus de chaque civilisation."
        ),
        TranscriptSegment(
            episodeId = 4L,
            startSeconds = 20,
            endSeconds = 42,
            text = "Au troisième siècle avant notre ère, le Mouseîon d'Alexandrie réunit sous un même toit un temple des muses, un observatoire et des salles d'étude."
        ),
        TranscriptSegment(
            episodeId = 4L,
            startSeconds = 42,
            endSeconds = 65,
            text = "Face au phare monumental éclairant la Méditerranée, les Ptolémées rêvent de rassembler la totalité du savoir écrit de l'humanité."
        ),
        TranscriptSegment(
            episodeId = 4L,
            startSeconds = 65,
            endSeconds = 90,
            text = "Pour ordonner des centaines de milliers de rouleaux de papyrus, le poète Callimaque invente les Pinakes, premier grand catalogue thématique."
        ),
        TranscriptSegment(
            episodeId = 4L,
            startSeconds = 90,
            endSeconds = 115,
            text = "Grâce à cette classification pionnière, savants et voyageurs pouvaient retrouver instantanément un traité d'astronomie ou une tragédie grecque."
        ),
        TranscriptSegment(
            episodeId = 4L,
            startSeconds = 115,
            endSeconds = 138,
            text = "C'est ici qu'Ératosthène compare l'ombre portée d'un obélisque à Alexandrie et d'un puits à Syène le jour du solstice d'été."
        ),
        TranscriptSegment(
            episodeId = 4L,
            startSeconds = 138,
            endSeconds = 155,
            text = "Avec un simple bâton et de la géométrie, il calcule la circonférence de la Terre avec une précision stupéfiante."
        ),
        TranscriptSegment(
            episodeId = 4L,
            startSeconds = 155,
            endSeconds = 190,
            text = "Des siècles plus tard, la philosophe et mathématicienne Hypatie incarnera jusqu'au bout l'esprit critique d'Alexandrie, transmis bien au-delà des flammes."
        ),

        // --- Episode 5: NASA - What Voyager Teaches Us From One Light-Day Away (0..2039s) ---
        TranscriptSegment(
            episodeId = 5L,
            startSeconds = 0,
            endSeconds = 55,
            text = "Jacob Pinter introduces NASA's Curious Universe: only two human-made spacecraft, Voyager 1 and Voyager 2, have ever left the Sun's protective bubble."
        ),
        TranscriptSegment(
            episodeId = 5L,
            startSeconds = 55,
            endSeconds = 195,
            text = "On November 18, 2026, Voyager 1 reaches one light-day from Earth—over 16 billion miles away, where a radio round trip takes 48 hours. Jamie Rankin reflects on this multi-generational milestone."
        ),
        TranscriptSegment(
            episodeId = 5L,
            startSeconds = 195,
            endSeconds = 270,
            text = "Launched in August and September 1977, Voyager 2 and Voyager 1 embarked on a Grand Tour taking advantage of a rare once-in-176-years alignment of the outer planets."
        ),
        TranscriptSegment(
            episodeId = 5L,
            startSeconds = 270,
            endSeconds = 345,
            text = "In 1979, the Voyagers reached Jupiter, spotting lightning on another planet for the first time, intense volcanoes on Io, and clues of a hidden liquid ocean under Europa's ice."
        ),
        TranscriptSegment(
            episodeId = 5L,
            startSeconds = 345,
            endSeconds = 405,
            text = "In 1980 and 1981, the twin probes swept past Saturn and its intricate rings before splitting paths: Voyager 1 headed upward above the planetary plane while Voyager 2 flew onward."
        ),
        TranscriptSegment(
            episodeId = 5L,
            startSeconds = 405,
            endSeconds = 455,
            text = "Voyager 2 visited Uranus in 1986—an icy blue world whose subtle atmospheric clouds still revealed dynamic clues about giant planet weather."
        ),
        TranscriptSegment(
            episodeId = 5L,
            startSeconds = 455,
            endSeconds = 510,
            text = "Three and a half years later in 1989, Voyager 2 reached Neptune, revealing the Great Dark Spot and the fastest winds ever measured in the solar system."
        ),
        TranscriptSegment(
            episodeId = 5L,
            startSeconds = 510,
            endSeconds = 660,
            text = "Before powering down their cameras, Voyager looked back to capture the Family Portrait and the Pale Blue Dot—Carl Sagan and Ed Stone unveiling Earth as less than a pixel from 4 billion miles away."
        ),
        TranscriptSegment(
            episodeId = 5L,
            startSeconds = 660,
            endSeconds = 900,
            text = "Carrying the Golden Record and its greetings in 55+ languages, the Voyagers entered their interstellar campaign, probing the heliosphere until Voyager 1 crossed the heliopause in 2012 and Voyager 2 in 2018."
        ),
        TranscriptSegment(
            episodeId = 5L,
            startSeconds = 900,
            endSeconds = 1065,
            text = "Heliophysicist Jamie Rankin explains how Voyager directly touches interstellar plasma, protons, and ripples from coronal mass ejections even a light-day away from Earth."
        ),
        TranscriptSegment(
            episodeId = 5L,
            startSeconds = 1065,
            endSeconds = 1320,
            text = "Jamie recalls arriving at Caltech six days after the heliopause crossing and being welcomed by Voyager Project Scientist Ed Stone, who led the team with patience and listening for 50 years."
        ),
        TranscriptSegment(
            episodeId = 5L,
            startSeconds = 1320,
            endSeconds = 1560,
            text = "Voyager 1's plasma wave instrument let scientists hear rising interstellar tones, proving plasma density increases beyond the Sun's protective magnetic shield—a place full of surprises."
        ),
        TranscriptSegment(
            episodeId = 5L,
            startSeconds = 1560,
            endSeconds = 1860,
            text = "Engineers carefully manage plutonium power margins and turn off heaters to buy extra science years, recovering from unexpected anomalies like a 48-hour communication blackout."
        ),
        TranscriptSegment(
            episodeId = 5L,
            startSeconds = 1860,
            endSeconds = 2039,
            text = "Looking back at Voyager's legacy—from the 1977 Earth-Moon crescent to Voyager 2 reaching one light-day around 2035—Jamie hopes it inspires humanity on how far teamwork can take us."
        ),

        // --- Episode 6: NASA - Welcome to the Dark Side (0..1525s) ---
        TranscriptSegment(
            episodeId = 6L,
            startSeconds = 0,
            endSeconds = 30,
            text = "Jacob Pinter opens this Curious Universe encore episode exploring the dark universe—the mysterious 95% of the cosmos made of dark matter and dark energy."
        ),
        TranscriptSegment(
            episodeId = 6L,
            startSeconds = 30,
            endSeconds = 120,
            text = "Astrophysicist Jason Rhodes shares the thrilling moment Euclid launched aboard a Falcon 9 rocket in July 2023 to map a third of the sky and measure the dark universe."
        ),
        TranscriptSegment(
            episodeId = 6L,
            startSeconds = 120,
            endSeconds = 210,
            text = "Before Euclid's launch, hosts Patty Boyd and astronomer Ami Choi explain that ordinary atoms are only 5% of the cosmos, while dark matter makes up about 25%—detected only through gravity."
        ),
        TranscriptSegment(
            episodeId = 6L,
            startSeconds = 210,
            endSeconds = 300,
            text = "From Fritz Zwicky's galaxy clusters to Vera Rubin's flat galaxy rotation curves, astronomers saw invisible dark matter scaffolding pulling galaxies together along cosmic filaments."
        ),
        TranscriptSegment(
            episodeId = 6L,
            startSeconds = 300,
            endSeconds = 480,
            text = "Even more mysterious is dark energy—roughly 70% of the universe—an unknown force driving cosmic expansion to accelerate faster and faster instead of slowing down under gravity."
        ),
        TranscriptSegment(
            episodeId = 6L,
            startSeconds = 480,
            endSeconds = 660,
            text = "To weigh the dark side, Euclid uses gravitational lensing: just as ripples on a swimming pool distort a penny underneath, massive clusters bend light from distant background galaxies."
        ),
        TranscriptSegment(
            episodeId = 6L,
            startSeconds = 660,
            endSeconds = 840,
            text = "Astronomers also measure cosmic expansion with Type Ia supernovas—standard-candle explosions acting like known-brightness flashlights across billions of light-years—and test candidates like MACHOs and WIMPs."
        ),
        TranscriptSegment(
            episodeId = 6L,
            startSeconds = 840,
            endSeconds = 960,
            text = "Together, ESA's Euclid (with NASA's infrared detectors) and NASA's upcoming Nancy Grace Roman Space Telescope will survey hundreds of millions of galaxies over a hundred times Hubble's field of view."
        ),
        TranscriptSegment(
            episodeId = 6L,
            startSeconds = 960,
            endSeconds = 1250,
            text = "Instead of needing hundreds of pointings to mosaic Andromeda, Roman can capture vast swaths of galaxies in one shot—while resolving deep cosmic mysteries about whether dark energy evolves over time."
        ),
        TranscriptSegment(
            episodeId = 6L,
            startSeconds = 1250,
            endSeconds = 1525,
            text = "Now sending down stunning early galaxy images and preparing cosmological releases, Euclid and Roman stand at the threshold of potentially rewriting our fundamental physics of the cosmos."
        )
    )

    fun getForEpisode(episodeId: Long): List<TranscriptSegment> =
        segments.filter { it.episodeId == episodeId }.sortedBy { it.startSeconds }
}
