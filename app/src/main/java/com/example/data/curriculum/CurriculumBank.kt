package com.example.data.curriculum

import com.example.model.CefrLevel
import com.example.model.ConversationTopic
import com.example.model.IrregularVerb
import com.example.model.VocabWord
import kotlin.math.abs

object CurriculumBank {

    val topics: List<ConversationTopic> = listOf(
        ConversationTopic(
            id = "cafe",
            emoji = "🍓",
            titleUk = "Сакура-кафе та десерти",
            titleEn = "Sakura Café & Desserts",
            subtitleUk = "Замовлення кави, мочі та спілкування з бариста",
            subtitleEn = "Ordering matcha, mochi & chatting with the barista",
            starterEnA1 = "Welcome to Sakura Café! What drink would you like today?",
            starterUkA1 = "Ласкаво просимо до Сакура-кафе! Який напій ви б хотіли сьогодні?",
            starterEnB1 = "Hey there! Today we have fresh strawberry matcha and warm taiyaki. What are you in the mood for?",
            starterUkB1 = "Привіт! Сьогодні у нас є свіжа полунична матча і теплі тайякі. Що б тобі хотілося?",
            starterEnC1 = "Good afternoon! Our seasonal sakura roast just arrived—would you care for a recommendation tailored to your taste?",
            starterUkC1 = "Доброго дня! Щойно прибула наша сезонна обсмажка сакури — бажаєте рекомендацію на ваш смак?",
            suggestedWords = listOf("order", "sweet", "recommend", "choose", "drink")
        ),
        ConversationTopic(
            id = "anime",
            emoji = "🌸",
            titleUk = "Аніме, манга та кіно",
            titleEn = "Anime, Manga & Cinema",
            subtitleUk = "Обговорення улюблених персонажів і сюжетів",
            subtitleEn = "Discussing favorite characters, plots & soundtracks",
            starterEnA1 = "Hi! Do you like watching anime? What is your favorite show?",
            starterUkA1 = "Привіт! Тобі подобається дивитися аніме? Яке твоє улюблене шоу?",
            starterEnB1 = "I just finished a fantastic slice-of-life series! Which anime or movie has inspired you lately?",
            starterUkB1 = "Я щойно додивилася чудовий серіал! Яке аніме чи фільм надихнуло тебе останнім часом?",
            starterEnC1 = "Let's talk storytelling—what makes an anime protagonist genuinely memorable to you?",
            starterUkC1 = "Поговорімо про сторітелінг — що робить головного героя аніме по-справжньому незабутнім для тебе?",
            suggestedWords = listOf("story", "character", "watch", "feel", "exciting")
        ),
        ConversationTopic(
            id = "travel",
            emoji = "✈️",
            titleUk = "Подорож до Токіо та Лондона",
            titleEn = "Travel & Airport Adventures",
            subtitleUk = "Аеропорт, готель, квитки та нові міста",
            subtitleEn = "Airport check-in, hotel stays & exploring cities",
            starterEnA1 = "Hello! Where are you traveling today? Do you have your ticket?",
            starterUkA1 = "Вітаю! Куди ви подорожуєте сьогодні? У вас є квиток?",
            starterEnB1 = "Your flight boards in an hour! What is the first place you plan to visit once you land?",
            starterUkB1 = "Посадка на ваш рейс за годину! Яке місце ви плануєте відвідати першим після прильоту?",
            starterEnC1 = "Navigating a bustling foreign city can be thrilling—how do you usually balance planned sightseeing with spontaneous wandering?",
            starterUkC1 = "Досліджувати жваве іноземне місто дуже захопливо — як ти зазвичай поєднуєш маршрут і спонтанні прогулянки?",
            suggestedWords = listOf("ticket", "arrive", "journey", "fly", "discover")
        ),
        ConversationTopic(
            id = "daily",
            emoji = "🎀",
            titleUk = "Друзі та буденне життя",
            titleEn = "Friends & Daily Routine",
            subtitleUk = "Плани на вихідні, хобі та настрій",
            subtitleEn = "Weekend plans, hobbies & catching up",
            starterEnA1 = "Good morning! How are you today? What did you do yesterday?",
            starterUkA1 = "Доброго ранку! Як твої справи сьогодні? Що ти робив(ла) вчора?",
            starterEnB1 = "Hey! It feels like a cozy weekend ahead. How do you usually recharge after a busy week?",
            starterUkB1 = "Привіт! Попереду затишні вихідні. Як ти зазвичай відновлюєш сили після насиченого тижня?",
            starterEnC1 = "Small daily rituals often shape our whole week—which habit has made the biggest difference in your routine recently?",
            starterUkC1 = "Маленькі щоденні ритуали часто формують увесь тиждень — яка звичка останнім часом найбільше змінила твій день?",
            suggestedWords = listOf("habit", "relax", "meet", "spend", "happy")
        ),
        ConversationTopic(
            id = "work",
            emoji = "💼",
            titleUk = "Співбесіда та проєкти",
            titleEn = "Job Interview & Career",
            subtitleUk = "Розкажи про сильні сторони та досвід",
            subtitleEn = "Talking about strengths, goals & teamwork",
            starterEnA1 = "Hello! Tell me about your dream job. What do you like to do?",
            starterUkA1 = "Вітаю! Розкажіть про роботу вашої мрії. Що ви любите робити?",
            starterEnB1 = "Thanks for joining the interview! Can you describe a project or task you are really proud of?",
            starterUkB1 = "Дякуємо, що приєдналися до співбесіди! Розкажіть про проєкт або завдання, яким ви пишаєтеся?",
            starterEnC1 = "Welcome! How do you approach tight deadlines when collaborating across different teams?",
            starterUkC1 = "Вітаємо! Як ви підходите до стислих дедлайнів під час співпраці між різними командами?",
            suggestedWords = listOf("team", "improve", "goal", "build", "achieve")
        ),
        ConversationTopic(
            id = "gaming",
            emoji = "🎮",
            titleUk = "Ігри, технології та ШІ",
            titleEn = "Gaming, Tech & AI",
            subtitleUk = "Кооперативні ігри, додатки та майбутнє",
            subtitleEn = "Co-op games, cool apps & digital creativity",
            starterEnA1 = "Hi player! Do you play games on your phone or computer?",
            starterUkA1 = "Привіт, гравцю! Ти граєш в ігри на телефоні чи комп'ютері?",
            starterEnB1 = "If you could design your own cozy RPG world, what kind of quest would players start with?",
            starterUkB1 = "Якби ти міг(могла) створити власний затишний RPG-світ, з якого квесту починали б гравці?",
            starterEnC1 = "Game mechanics can actually make language learning addictive—which reward system motivates you the most?",
            starterUkC1 = "Ігрові механіки справді роблять вивчення мов захопливим — яка система нагород мотивує тебе найбільше?",
            suggestedWords = listOf("level", "create", "win", "challenge", "design")
        )
    )

    val vocabularyBank: List<VocabWord> = listOf(
        // A1 - A2
        VocabWord("w1", "cozy", "/ˈkəʊ.zi/", "adj", "затишний", CefrLevel.A1, "This pink café feels very cozy.", "Це рожеве кафе дуже затишне.", "Warm, comfortable, and relaxing."),
        VocabWord("w2", "journey", "/ˈdʒɜː.ni/", "noun", "подорож", CefrLevel.A1, "Our train journey was peaceful.", "Наша подорож потягом була спокійною.", "An act of traveling from one place to another."),
        VocabWord("w3", "smile", "/smaɪl/", "verb/noun", "усміхатися / усмішка", CefrLevel.A1, "She gave me a warm smile.", "Вона подарувала мені теплу усмішку.", "A happy expression made by turning up the corners of the mouth."),
        VocabWord("w4", "morning", "/ˈmɔː.nɪŋ/", "noun", "ранок", CefrLevel.A1, "I study English every morning.", "Я вчу англійську щоранку.", "The early part of the day before noon."),
        VocabWord("w5", "dream", "/driːm/", "noun/verb", "мрія / мріяти", CefrLevel.A1, "My dream is to visit Kyoto.", "Моя мрія — відвідати Кіото.", "A strong hope or goal for the future."),
        VocabWord("w6", "favorite", "/ˈfeɪ.vər.ɪt/", "adj", "улюблений", CefrLevel.A1, "Matcha latte is my favorite drink.", "Матча-лате — мій улюблений напій.", "Liked more than all other similar things."),
        VocabWord("w7", "friend", "/frend/", "noun", "друг / подруга", CefrLevel.A1, "My best friend loves anime.", "Мій найкращий друг обожнює аніме.", "Someone you know well, trust, and enjoy spending time with."),
        VocabWord("w8", "music", "/ˈmjuː.zɪk/", "noun", "музика", CefrLevel.A1, "Soft music helps me focus.", "Спокійна музика допомагає мені зосередитись.", "Pleasant sounds arranged with rhythm and melody."),
        VocabWord("w9", "bright", "/braɪt/", "adj", "яскравий", CefrLevel.A1, "The sakura blossoms look bright today.", "Цвіт сакури сьогодні виглядає яскраво.", "Full of light, vivid color, or cheerful energy."),
        VocabWord("w10", "learn", "/lɜːn/", "verb", "вчити, дізнаватися", CefrLevel.A1, "I learn ten new words every day.", "Я вчу десять нових слів щодня.", "To gain knowledge or a new skill through study or practice."),
        VocabWord("w11", "practice", "/ˈpræk.tɪs/", "noun/verb", "практика / практикувати", CefrLevel.A2, "Daily practice builds real confidence.", "Щоденна практика формує впевненість.", "Doing an activity regularly so you become better at it."),
        VocabWord("w12", "habit", "/ˈhæb.ɪt/", "noun", "звичка", CefrLevel.A2, "Reading before sleep is a great habit.", "Читання перед сном — чудова звичка.", "Something you do often and almost automatically."),
        VocabWord("w13", "curious", "/ˈkjʊə.ri.əs/", "adj", "допитливий", CefrLevel.A2, "Curious learners ask great questions.", "Допитливі учні ставлять чудові запитання.", "Eager to know, discover, or learn new things."),
        VocabWord("w14", "polite", "/pəˈlaɪt/", "adj", "ввічливий", CefrLevel.A2, "It is polite to say thank you.", "Казати «дякую» — це ввічливо.", "Showing respect and good manners toward other people."),
        VocabWord("w15", "memory", "/ˈmem.ər.i/", "noun", "пам'ять / спогад", CefrLevel.A2, "That trip became a sweet memory.", "Та поїздка стала приємним спогадом.", "Something you remember from the past, or the ability to recall things."),
        VocabWord("w16", "excited", "/ɪkˈsaɪ.tɪd/", "adj", "схвильований, радісний", CefrLevel.A2, "I am excited about the quiz!", "Я в захваті від сьогоднішнього квізу!", "Feeling very happy, enthusiastic, and eager."),
        VocabWord("w17", "snack", "/snæk/", "noun", "перекус", CefrLevel.A2, "Strawberry mochi is a tasty snack.", "Полуничні мочі — смачний перекус.", "A small portion of food eaten between regular meals."),
        VocabWord("w18", "weather", "/ˈweð.ər/", "noun", "погода", CefrLevel.A2, "The spring weather feels gentle.", "Весняна погода здається ніжною.", "The temperature, wind, sun, or rain outside at a place and time."),
        VocabWord("w19", "explore", "/ɪkˈsplɔːr/", "verb", "досліджувати", CefrLevel.A2, "Let's explore a new topic together.", "Дослідімо нову тему разом.", "To travel around or examine a topic in detail to learn about it."),
        VocabWord("w20", "quiet", "/ˈkwaɪ.ət/", "adj", "тихий, спокійний", CefrLevel.A2, "We found a quiet library corner.", "Ми знайшли тихий куточок у бібліотеці.", "Making very little noise; calm and peaceful."),

        // B1 - B2
        VocabWord("w21", "improve", "/ɪmˈpruːv/", "verb", "покращувати", CefrLevel.B1, "Speaking aloud will improve your fluency.", "Говоріння вголос покращить твою швидкість мовлення.", "To make something better or become more skilled."),
        VocabWord("w22", "confident", "/ˈkɒn.fɪ.dənt/", "adj", "впевнений", CefrLevel.B1, "You sound much more confident now.", "Зараз ти звучиш набагато впевненіше.", "Feeling sure about your abilities or decisions."),
        VocabWord("w23", "challenge", "/ˈtʃæl.ɪndʒ/", "noun/verb", "виклик / кидати виклик", CefrLevel.B1, "Today's homework challenge is fun.", "Сьогоднішній челендж домашнього завдання веселий.", "A difficult task that tests your skill and determination."),
        VocabWord("w24", "inspire", "/ɪnˈspaɪər/", "verb", "надихати", CefrLevel.B1, "Great stories inspire people to grow.", "Чудові історії надихають людей зростати.", "To fill someone with the desire or confidence to create or act."),
        VocabWord("w25", "achieve", "/əˈtʃiːv/", "verb", "досягати", CefrLevel.B1, "Small steps help you achieve big goals.", "Малі кроки допомагають досягти великих цілей.", "To successfully reach a goal through effort."),
        VocabWord("w26", "opinion", "/əˈpɪn.jən/", "noun", "думка, погляд", CefrLevel.B1, "I would love to hear your opinion.", "Мені дуже цікаво почути твою думку.", "A personal view, belief, or judgment about something."),
        VocabWord("w27", "creative", "/kriˈeɪ.tɪv/", "adj", "креативний", CefrLevel.B1, "Writing sentences is a creative exercise.", "Складання речень — творча вправа.", "Using imagination to produce original ideas or work."),
        VocabWord("w28", "focus", "/ˈfəʊ.kəs/", "verb/noun", "зосереджуватись / фокус", CefrLevel.B1, "Stay calm and focus on one goal.", "Зберігай спокій і зосередься на одній цілі.", "To give full attention to one specific task or idea."),
        VocabWord("w29", "discover", "/dɪˈskʌv.ər/", "verb", "відкривати нове", CefrLevel.B1, "You will discover new idioms here.", "Тут ти відкриєш для себе нові ідіоми.", "To find out or notice something for the first time."),
        VocabWord("w30", "patient", "/ˈpeɪ.ʃənt/", "adj", "терплячий", CefrLevel.B1, "Be patient with your progress.", "Будь терплячим(ою) до свого прогресу.", "Able to wait calmly without getting annoyed or rushing."),
        VocabWord("w31", "fluent", "/ˈfluː.ənt/", "adj", "вільний (про мову)", CefrLevel.B2, "She became fluent in two years.", "Вона заговорила вільно за два роки.", "Able to express ideas smoothly, naturally, and easily in a language."),
        VocabWord("w32", "persuade", "/pəˈsweɪd/", "verb", "переконувати", CefrLevel.B2, "He tried to persuade his team.", "Він намагався переконати свою команду.", "To convince someone to do or believe something through reasoning."),
        VocabWord("w33", "resilient", "/rɪˈzɪl.i.ənt/", "adj", "стійкий, витривалий", CefrLevel.B2, "Resilient learners turn mistakes into fuel.", "Стійкі учні перетворюють помилки на паливо.", "Able to recover quickly and keep going after setbacks."),
        VocabWord("w34", "atmosphere", "/ˈæt.mə.sfɪər/", "noun", "атмосфера", CefrLevel.B2, "The anime club has a warm atmosphere.", "В аніме-клубі панує тепла атмосфера.", "The mood, feeling, or character of a place or environment."),
        VocabWord("w35", "reliable", "/rɪˈlaɪ.ə.bəl/", "adj", "надійний", CefrLevel.B2, "A reliable study routine brings results.", "Надійний графік навчання приносить результати.", "Consistently trustworthy and dependable over time."),
        VocabWord("w36", "ambitious", "/æmˈbɪʃ.əs/", "adj", "амбітний", CefrLevel.B2, "She set an ambitious goal for autumn.", "Вона поставила амбітну ціль на осінь.", "Having a strong desire to achieve challenging or high goals."),
        VocabWord("w37", "collaborate", "/kəˈlæb.ə.reɪt/", "verb", "співпрацювати", CefrLevel.B2, "Classmates collaborate on creative dialogues.", "Однокласники співпрацюють над творчими діалогами.", "To work together with others toward a shared outcome."),
        VocabWord("w38", "consistent", "/kənˈsɪs.tənt/", "adj", "послідовний, регулярний", CefrLevel.B2, "Consistent effort beats occasional cramming.", "Послідовні зусилля перемагають епізодичне зубріння.", "Acting or performing in the same steady way over time."),
        VocabWord("w39", "gratitude", "/ˈɡræt.ɪ.tʃuːd/", "noun", "вдячність", CefrLevel.B2, "He expressed gratitude for his mentor's patience.", "Він висловив вдячність за терпіння наставника.", "A deep feeling of thankfulness and appreciation."),
        VocabWord("w40", "essential", "/ɪˈsen.ʃəl/", "adj", "необхідний, ключовий", CefrLevel.B2, "Context is essential for memorizing new verbs.", "Контекст є ключовим для запам'ятовування дієслів.", "Completely necessary and fundamental."),

        // C1
        VocabWord("w41", "eloquent", "/ˈel.ə.kwənt/", "adj", "красномовний", CefrLevel.C1, "Her eloquent reply impressed everyone.", "Її красномовна відповідь вразила всіх.", "Fluent, expressive, and persuasive in speaking or writing."),
        VocabWord("w42", "nuance", "/ˈnjuː.ɑːns/", "noun", "нюанс, тонкість", CefrLevel.C1, "Context reveals the subtle nuance of a phrase.", "Контекст розкриває тонкий нюанс фрази.", "A subtle difference or shade of meaning, expression, or tone."),
        VocabWord("w43", "persevere", "/ˌpɜː.sɪˈvɪər/", "verb", "наполегливо йти до мети", CefrLevel.C1, "If you persevere, mastery naturally follows.", "Якщо ти не здаєшся, майстерність приходить природно.", "To continue steadily toward a goal despite difficulty or delay."),
        VocabWord("w44", "vivid", "/ˈvɪv.ɪd/", "adj", "яскравий, образний", CefrLevel.C1, "The author painted a vivid autumn scene.", "Автор змалював яскраву осінню сцену.", "Producing strong, clear, lifelike images in the mind."),
        VocabWord("w45", "adaptable", "/əˈdæp.tə.bəl/", "adj", "гнучкий, адаптивний", CefrLevel.C1, "An adaptable mind thrives in new places.", "Гнучкий розум процвітає в нових місцях.", "Able to adjust smoothly to new conditions or challenges."),
        VocabWord("w46", "articulate", "/ɑːˈtɪk.jə.lət/", "verb/adj", "чітко формулювати", CefrLevel.C1, "Reading aloud helps you articulate subtle ideas.", "Читання вголос допомагає чітко формулювати тонкі ідеї.", "To express thoughts clearly, coherently, and effectively."),
        VocabWord("w47", "intriguing", "/ɪnˈtriː.ɡɪŋ/", "adj", "інтригуючий, захопливий", CefrLevel.C1, "That plot twist raised an intriguing question.", "Той поворот сюжету викликав інтригуюче запитання.", "Arousing strong curiosity or fascination."),
        VocabWord("w48", "profound", "/prəˈfaʊnd/", "adj", "глибокий, змістовний", CefrLevel.C1, "A single proverb can carry profound wisdom.", "Одне прислів'я може нести глибоку мудрість.", "Having deep meaning, insight, or emotional intensity."),
        VocabWord("w49", "serene", "/səˈriːn/", "adj", "безтурботний, спокійний", CefrLevel.C1, "Drifting petals created a serene atmosphere.", "Летючі пелюстки створили безтурботну атмосферу.", "Calm, untroubled, and deeply peaceful."),
        VocabWord("w50", "synthesize", "/ˈsɪn.θə.saɪz/", "verb", "поєднувати, синтезувати", CefrLevel.C1, "Advanced speakers synthesize grammar and emotion effortlessly.", "Просунуті мовці легко поєднують граматику та емоції.", "To combine separate ideas or elements into a coherent whole.")
    )

    val irregularVerbs: List<IrregularVerb> = listOf(
        IrregularVerb("v1", "go", "went", "gone", "/ɡəʊ/", "йти, їхати", "Yesterday I went to the sakura park.", "Учора я ходив(ла) до парку сакур.", "Рух і дії", "Motion & Action"),
        IrregularVerb("v2", "see", "saw", "seen", "/siː/", "бачити", "Have you seen that new anime movie?", "Ти бачив(ла) той новий аніме-фільм?", "Сприйняття", "Perception"),
        IrregularVerb("v3", "write", "wrote", "written", "/raɪt/", "писати", "She wrote three sentences in English.", "Вона написала три речення англійською.", "Навчання", "Learning"),
        IrregularVerb("v4", "speak", "spoke", "spoken", "/spiːk/", "говорити", "We spoke about travel for ten minutes.", "Ми говорили про подорожі десять хвилин.", "Спілкування", "Communication"),
        IrregularVerb("v5", "take", "took", "taken", "/teɪk/", "брати", "He took a photo of the cherry blossoms.", "Він зробив фото цвіту сакури.", "Повсякдення", "Everyday"),
        IrregularVerb("v6", "make", "made", "made", "/meɪk/", "робити, створювати", "I made a cup of sweet matcha tea.", "Я зробив(ла) чашку солодкого чаю матча.", "Творчість", "Creation"),
        IrregularVerb("v7", "know", "knew", "known", "/nəʊ/", "знати", "I knew the answer to that quiz question!", "Я знав(ла) відповідь на те питання квізу!", "Мислення", "Cognition"),
        IrregularVerb("v8", "think", "thought", "thought", "/θɪŋk/", "думати", "They thought carefully before replying.", "Вони уважно подумали перед відповіддю.", "Мислення", "Cognition"),
        IrregularVerb("v9", "find", "found", "found", "/faɪnd/", "знаходити", "We found a cozy café near the station.", "Ми знайшли затишне кафе біля станції.", "Повсякдення", "Everyday"),
        IrregularVerb("v10", "give", "gave", "given", "/ɡɪv/", "давати", "My tutor gave me helpful feedback.", "Мій репетитор дав мені корисний відгук.", "Спілкування", "Communication"),
        IrregularVerb("v11", "feel", "felt", "felt", "/fiːl/", "відчувати", "I felt proud after finishing my homework.", "Я відчув(ла) гордість після домашнього завдання.", "Емоції", "Emotions"),
        IrregularVerb("v12", "come", "came", "come", "/kʌm/", "приходити", "Spring came early with pink petals.", "Весна прийшла рано з рожевими пелюстками.", "Рух і дії", "Motion & Action"),
        IrregularVerb("v13", "read", "read", "read", "/riːd/", "читати", "She read two chapters before dinner.", "Вона прочитала два розділи до вечері.", "Навчання", "Learning"),
        IrregularVerb("v14", "buy", "bought", "bought", "/baɪ/", "купувати", "I bought a pink notebook for vocabulary.", "Я купив(ла) рожевий зошит для слів.", "Повсякдення", "Everyday"),
        IrregularVerb("v15", "bring", "brought", "brought", "/brɪŋ/", "приносити", "He brought warm pastries to the study club.", "Він приніс теплу випічку до навчального клубу.", "Повсякдення", "Everyday"),
        IrregularVerb("v16", "begin", "began", "begun", "/bɪˈɡɪn/", "починати", "We began our daily quiz with a smile.", "Ми почали щоденний квіз з усмішкою.", "Рух і дії", "Motion & Action"),
        IrregularVerb("v17", "choose", "chose", "chosen", "/tʃuːz/", "обирати", "I chose the café topic for today's chat.", "Я обрав(ла) тему кафе для сьогоднішнього чату.", "Мислення", "Cognition"),
        IrregularVerb("v18", "drink", "drank", "drunk", "/drɪŋk/", "пити", "She drank iced tea while studying.", "Вона пила холодний чай під час навчання.", "Повсякдення", "Everyday"),
        IrregularVerb("v19", "eat", "ate", "eaten", "/iːt/", "їсти", "Have you ever eaten strawberry mochi?", "Ти колись їв(ла) полуничні мочі?", "Повсякдення", "Everyday"),
        IrregularVerb("v20", "fly", "flew", "flown", "/flaɪ/", "літати", "Birds flew above the blossom trees.", "Птахи літали над квітучими деревами.", "Рух і дії", "Motion & Action"),
        IrregularVerb("v21", "forget", "forgot", "forgotten", "/fəˈɡet/", "забувати", "I almost forgot my umbrella at school.", "Я ледь не забув(ла) парасольку в школі.", "Мислення", "Cognition"),
        IrregularVerb("v22", "get", "got", "gotten", "/ɡet/", "отримувати", "You got three gold stars in the game!", "Ти отримав(ла) три золоті зірки у грі!", "Досягнення", "Achievement"),
        IrregularVerb("v23", "grow", "grew", "grown", "/ɡrəʊ/", "рости, зростати", "Your English skills have grown so fast.", "Твої навички англійської так швидко виросли.", "Досягнення", "Achievement"),
        IrregularVerb("v24", "hear", "heard", "heard", "/hɪər/", "чути", "I heard a gentle melody in the park.", "Я почув(ла) ніжну мелодію в парку.", "Сприйняття", "Perception"),
        IrregularVerb("v25", "keep", "kept", "kept", "/kiːp/", "тримати, зберігати", "She kept a streak for fourteen days.", "Вона тримала серію чотирнадцять днів.", "Досягнення", "Achievement"),
        IrregularVerb("v26", "learn", "learnt", "learnt", "/lɜːn/", "вчити(ся)", "We learnt five irregular verbs today.", "Ми вивчили п'ять неправильних дієслів сьогодні.", "Навчання", "Learning"),
        IrregularVerb("v27", "meet", "met", "met", "/miːt/", "зустрічати", "I met a friendly traveler at the café.", "Я зустрів(ла) привітного мандрівника в кафе.", "Спілкування", "Communication"),
        IrregularVerb("v28", "run", "ran", "run", "/rʌn/", "бігти", "They ran to catch the morning train.", "Вони побігли, щоб встигнути на ранковий потяг.", "Рух і дії", "Motion & Action"),
        IrregularVerb("v29", "send", "sent", "sent", "/send/", "надсилати", "He sent a cheerful message to his friend.", "Він надіслав життєрадісне повідомлення другу.", "Спілкування", "Communication"),
        IrregularVerb("v30", "sing", "sang", "sung", "/sɪŋ/", "співати", "She sang the opening song from her favorite show.", "Вона заспівала пісню з улюбленого шоу.", "Творчість", "Creation"),
        IrregularVerb("v31", "teach", "taught", "taught", "/tiːtʃ/", "навчати", "Sakura taught me how to use past tenses.", "Сакура навчила мене використовувати минулий час.", "Навчання", "Learning"),
        IrregularVerb("v32", "tell", "told", "told", "/tel/", "розповідати", "Grandma told us a lovely legend.", "Бабуся розповіла нам чарівну легенду.", "Спілкування", "Communication"),
        IrregularVerb("v33", "understand", "understood", "understood", "/ˌʌn.dəˈstænd/", "розуміти", "I understood the whole dialogue easily!", "Я легко зрозумів(ла) весь діалог!", "Мислення", "Cognition"),
        IrregularVerb("v34", "win", "won", "won", "/wɪn/", "перемагати", "Our team won the sakura quest badge.", "Наша команда виграла значок квесту сакури.", "Досягнення", "Achievement"),
        IrregularVerb("v35", "draw", "drew", "drawn", "/drɔː/", "малювати", "She drew a cute chibi fox in her sketchbook.", "Вона намалювала милу чібі-лисичку в скетчбуку.", "Творчість", "Creation")
    )

    fun selectDailyWords(
        dayKey: String,
        level: CefrLevel,
        rotationOffset: Int = 0,
        includeStretch: Boolean = false,
        excludedWords: Set<String> = emptySet()
    ): List<VocabWord> {
        val seed = abs(dayKey.hashCode()) + rotationOffset * 5
        val levelCore = vocabularyBank.filter { it.level == level }.ifEmpty { vocabularyBank }
        val corePool = levelCore.filter { it.word.lowercase() !in excludedWords }.ifEmpty { levelCore }
        val nextLevel = level.next()
        val stretchAll = if (includeStretch && nextLevel != level) {
            vocabularyBank.filter { it.level == nextLevel }
        } else {
            emptyList()
        }
        val stretchPool = stretchAll.filter { it.word.lowercase() !in excludedWords }.ifEmpty { stretchAll }

        val picked = mutableListOf<VocabWord>()
        val stretchTargetCount = if (stretchPool.isNotEmpty()) 2 else 0
        val coreTargetCount = 5 - stretchTargetCount

        for (i in 0 until coreTargetCount) {
            val idx = (seed + i * 3) % corePool.size
            val candidate = corePool[idx]
            if (picked.none { it.id == candidate.id }) {
                picked.add(candidate)
            }
        }
        for (word in corePool) {
            if (picked.size >= coreTargetCount) break
            if (picked.none { it.id == word.id }) picked.add(word)
        }

        if (stretchPool.isNotEmpty()) {
            for (i in 0 until stretchTargetCount) {
                val idx = (seed + i * 3) % stretchPool.size
                val candidate = stretchPool[idx]
                if (picked.none { it.id == candidate.id }) {
                    picked.add(candidate)
                }
            }
            for (word in stretchPool) {
                if (picked.size >= 5) break
                if (picked.none { it.id == word.id }) picked.add(word)
            }
        }

        for (word in vocabularyBank) {
            if (picked.size >= 5) break
            if (picked.none { it.id == word.id }) picked.add(word)
        }
        return picked.take(5)
    }

    fun selectDailyIrregularVerbs(
        dayKey: String,
        rotationOffset: Int = 0,
        excludedWords: Set<String> = emptySet()
    ): List<IrregularVerb> {
        val seed = abs(dayKey.hashCode()) + rotationOffset * 5
        val freshPool = irregularVerbs.filter { it.v1.lowercase() !in excludedWords }.ifEmpty { irregularVerbs }
        val picked = mutableListOf<IrregularVerb>()
        for (i in 0 until 5) {
            val idx = (seed + i * 7) % freshPool.size
            val candidate = freshPool[idx]
            if (picked.none { it.id == candidate.id }) {
                picked.add(candidate)
            }
        }
        for (verb in freshPool) {
            if (picked.size >= 5) break
            if (picked.none { it.id == verb.id }) picked.add(verb)
        }
        for (verb in irregularVerbs) {
            if (picked.size >= 5) break
            if (picked.none { it.id == verb.id }) picked.add(verb)
        }
        return picked.take(5)
    }
}
