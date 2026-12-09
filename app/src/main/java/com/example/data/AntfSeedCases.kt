package com.example.data

object AntfSeedCases {
    val HISTORICAL_DDC_DRIVES: List<HistoricalDdcDrive> = listOf(
        HistoricalDdcDrive(1, "21.06.2021", "Distt Level, Ferozepur", 4, 4.735, 0.0, 0, 0.0, 0.0),
        HistoricalDdcDrive(2, "22.06.2021", "Distt Level, Fazilka", 1, 0.130, 0.0, 0, 0.0, 0.0),
        HistoricalDdcDrive(3, "28.10.2021", "Range Level", 19, 2.416, 0.0, 0, 0.0, 0.0),
        HistoricalDdcDrive(6, "13.04.2022", "Range Level", 9, 0.240, 0.0, 1250, 0.0, 0.0),
        HistoricalDdcDrive(12, "09.09.2023", "Range Level", 6, 0.162, 0.0, 19610, 0.0, 0.0),
        HistoricalDdcDrive(14, "15.12.2023", "Range Level", 22, 5.344, 0.0, 0, 19.5, 0.0),
        HistoricalDdcDrive(17, "07.06.2024", "High Level", 1, 6.930, 0.0, 0, 0.0, 0.0),
        HistoricalDdcDrive(19, "08.10.2024", "Range Level", 7, 0.0, 16.772, 0, 0.0, 0.0),
        HistoricalDdcDrive(20, "30.11.2024", "High Level", 1, 0.0, 0.0, 155880, 0.0, 0.0),
        HistoricalDdcDrive(21, "30.11.2024", "Range Level", 14, 8.077, 0.0, 950, 0.0, 0.0),
        HistoricalDdcDrive(23, "12.08.2025", "Range Level", 29, 21.522, 0.0, 6950, 0.0, 0.0),
        HistoricalDdcDrive(25, "12.03.2026", "Range Level", 37, 38.763, 0.0, 26180, 0.0, 0.0),
        HistoricalDdcDrive(27, "04.04.2026", "High Level", 2, 58.144, 0.0, 0, 0.0, 0.0),
        HistoricalDdcDrive(28, "02.07.2026", "Range Level", 3, 0.0, 8.370, 0, 0.0, 0.0),
        HistoricalDdcDrive(29, "09.07.2026", "Range Level", 14, 11.484, 0.0, 12890, 0.0, 0.502),
        HistoricalDdcDrive(30, "26.08.2026", "High Level", 1, 5.690, 0.0, 0, 0.0, 0.0),
        HistoricalDdcDrive(31, "22.10.2026", "Range Level", 13, 18.792, 0.0, 0, 0.0, 1.010)
    )

    fun initialCases(userId: String): List<FirCase> = listOf(
        FirCase("2026-272", userId, "272", 2026, "2026-11-23", "PS ANTF SAS Nagar", "Mamdot", "21-C NDPS Act", "Commercial", "UI", "SI Satpal 107/FZR", "Insp. Harkirat Singh / DSP ANTF", "N.R.", "FSL Pending", "Heroin", 1020, 20, 1000, "Hero Splendor PB-05-AV-3460", "In PS Malkhana", listOf(
            AccusedPerson("Raj Singh @ Raju", "PS Mamdot, Ferozepur", "Main Accused", "23-11-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-262", userId, "262", 2026, "2026-11-11", "PS ANTF SAS Nagar", "Sadar Ferozepur", "21 NDPS Act", "Commercial", "UI", "Insp. Hardev Singh 800/FZR", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin", 1507, 20, 1487, "Bajaj Platina Without No.", "In PS Malkhana", listOf(
            AccusedPerson("Gurpreet Singh @ Gopi s/o Sukhchain Singh", "Sooba Qadim, PS Sadar Ferozepur", "Main Accused", "11-11-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-259", userId, "259", 2026, "2026-11-05", "PS ANTF SAS Nagar", "Ferozepur Range", "25 Arms Act", "Without Recovery", "UI", "ASI Dildar Singh 475/Moga", "Sh. Bhupinder Singh PPS", "N/A", "Arms Case Property", "Pistols", 0, 0, 0, "Illicit Pistols Seized", "Case Property", listOf(
            AccusedPerson("Unknown Accused (FIR 259/2026)", "Under Investigation", "Accused", "Pending", "Not Arrested", "-")
        )),
        FirCase("2026-251", userId, "251", 2026, "2026-10-28", "PS ANTF SAS Nagar", "Border Belt FZR", "10, 11, 12 Aircraft Act", "Without Recovery", "UI", "ASI Jagsir Singh 92/Moga", "Sh. Bhupinder Singh PPS", "N/A", "Drone Case Property", "Drone", 0, 0, 0, "01 Country-Made Drone", "Case Property", listOf(
            AccusedPerson("Unknown Drone Operator (FIR 251/2026)", "Indo-Pak Border Sector", "Accused", "Pending", "Not Arrested", "-")
        )),
        FirCase("2026-249", userId, "249", 2026, "2026-10-23", "PS ANTF SAS Nagar", "Guruharsahai", "21-C NDPS Act", "Heavy", "UI", "SI Satpal 107/FZR", "Sh. Pirthipal Singh PPS", "N.R.", "FSL Pending", "Heroin", 15267, 60, 15207, "Splendor PB-05-AW-0953 + ₹3,86,000", "In PS Malkhana", listOf(
            AccusedPerson("Simon Singh @ Saimal s/o Piara Singh", "Changa Rai Hithar, Ferozepur", "Main Accused", "23-10-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Harbhajan Singh @ Babbu s/o Satpal Singh", "Changa Rai Hithar, Ferozepur", "Co-Accused", "23-10-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-241", userId, "241", 2026, "2026-10-16", "PS ANTF SAS Nagar", "Sadar Jalalabad", "21, 22 NDPS Act", "Commercial", "UI", "ASI Dildar Singh 475/Moga", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin + ICE", 824, 20, 804, "Bajaj CT-100 PB-22-N-3674 (584g Heroin + 240g ICE)", "In PS Malkhana", listOf(
            AccusedPerson("Gurpreet Singh @ Gopi s/o Jaswant Singh", "Fattu Wala, PS Sadar Jalalabad", "Main Accused", "16-10-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Amrik Singh @ Babbu s/o Gurmail Singh", "Dhani Gariba Sandar, Jalalabad", "Co-Accused", "16-10-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Karan Singh s/o Ram Singh", "Chak Bajida @ Tahli Wala, Jalalabad", "Nominated u/s 29 (18-10-2026)", "Pending", "Not Arrested", "-")
        )),
        FirCase("2026-234", userId, "234", 2026, "2026-10-08", "PS ANTF SAS Nagar", "Sadar Ferozepur", "18, 21 NDPS Act", "Heavy", "UI", "ASI Suneet Kumar", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin + Opium", 3483, 70, 3413, "2,478g Heroin + 1,005g Opium", "N/A", listOf(
            AccusedPerson("Sandeep Singh @ Seepi s/o Balwinder Singh", "Churhiwala, PS Sadar Ferozepur", "Main Accused", "08-10-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Satpal Singh @ Kaka s/o Jarnail Singh", "Churhiwala, PS Sadar Ferozepur", "Co-Accused", "08-10-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-231", userId, "231", 2026, "2026-10-04", "PS ANTF SAS Nagar", "Makhu / Mamdot", "21 NDPS Act, 25 Arms Act", "Heavy", "UI", "ASI Dildar Singh 475/Moga", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin", 6340, 20, 6320, "01 Pistol Zigana .30 + Magazine", "Case Property", listOf(
            AccusedPerson("Gurpreet Singh @ Gori s/o Lakhvir Singh", "Ranga Tibbi, PS Makhu", "Main Accused", "04-10-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Gurmeet Singh @ Bunty s/o Mukhtiar Singh", "Ganddu Kilcha, PS Mamdot", "Co-Accused", "04-10-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Gurpreet Singh @ Gori s/o Pritam Singh", "Ganddu Kilcha, PS Mamdot", "Co-Accused", "04-10-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Karamjit Singh @ Sheeni s/o Pritam Singh", "Ganddu Kilcha, PS Mamdot", "Co-Accused", "04-10-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-225", userId, "225", 2026, "2026-09-25", "PS ANTF SAS Nagar", "Sadar Ferozepur", "21-C, 23, 29 NDPS Act", "Heavy", "UI", "SI Satpal 107/FZR", "Sh. Pirthipal Singh PPS", "N.R.", "FSL Pending", "Heroin", 19820, 40, 19780, "Nil", "N/A", listOf(
            AccusedPerson("Baljinder Singh @ Rocky s/o Balveer Singh", "Village Langeana, PS Sadar FZR", "Main Accused", "25-09-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Manjeet Singh @ Gagandeep s/o Bagicha Singh", "Village Langeana, PS Sadar FZR", "Co-Accused", "25-09-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Gurmukh Singh @ Dammi s/o Sukhchain Singh", "Village Jakhwaran, PS Sadar FZR", "Nominated u/s 29 (30-09-2026)", "30-09-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Satnam Singh @ Sattu s/o Veer Singh", "Village Jakhwaran, PS Sadar FZR", "Nominated u/s 29 (30-09-2026)", "30-09-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-203", userId, "203", 2026, "2026-09-07", "PS ANTF SAS Nagar", "Sadar Ferozepur", "21 NDPS Act", "Heavy", "UI", "SI Chander Shekhar 18/FZK", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin", 2052, 20, 2032, "Motorcycle PB-05-AP-5725", "In PS Malkhana", listOf(
            AccusedPerson("Lovejeet @ Love s/o Baldev", "Basti Balmiki Nathu Wala, PS Sadar FZR", "Main Accused", "07-09-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Gurpreet @ Gori @ Billa s/o Dharminder", "Basti Balmiki Nathu Wala, PS Sadar FZR", "Co-Accused", "07-09-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-202", userId, "202", 2026, "2026-09-07", "PS ANTF SAS Nagar", "Guruharsahai", "21 NDPS Act", "Heavy", "UI", "SI Satpal 107/FZR", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin", 2022, 20, 2002, "Hero Splendor Plus PB-77-6264", "In PS Malkhana", listOf(
            AccusedPerson("Jarman Singh s/o Boodh Singh", "Duleke Nathu Wala, PS Guruharsahai", "Main Accused", "07-09-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Jaspal Singh s/o Hansa Singh", "Chak Madike, PS Guruharsahai", "Co-Accused", "07-09-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-193", userId, "193", 2026, "2026-08-29", "PS ANTF SAS Nagar", "Ferozepur Range", "21 NDPS Act", "Commercial", "UI", "ASI Suneet Kumar", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin", 426, 10, 416, "Splendor Plus PB-24-K-6895", "In PS Malkhana", listOf(
            AccusedPerson("Accused (FIR 193/2026)", "Ferozepur Range", "Main Accused", "29-08-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-185", userId, "185", 2026, "2026-08-23", "PS ANTF SAS Nagar", "Ferozepur Range", "21 NDPS Act", "Commercial", "UI", "SI Satpal 107/FZR", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin", 318, 10, 308, "Nil", "N/A", listOf(
            AccusedPerson("Accused (FIR 185/2026)", "Ferozepur Range", "Main Accused", "23-08-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-182", userId, "182", 2026, "2026-08-19", "PS ANTF SAS Nagar", "Ferozepur Range", "21 NDPS Act", "Heavy", "UI", "SI Satpal 107/FZR", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin", 5530, 20, 5510, "Toyota Etios PB-10-DR-8501", "In PS Malkhana", listOf(
            AccusedPerson("Ajay Kumar & Co-Accused", "Ferozepur Range", "Main Accused", "19-08-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-180", userId, "180", 2026, "2026-08-11", "PS ANTF SAS Nagar", "Sadar Ferozepur", "21 NDPS Act", "Commercial", "UI", "SI Satpal 107/FZR", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin", 521, 10, 511, "Motorcycle", "In PS Malkhana", listOf(
            AccusedPerson("Manjeet s/o Jaspal Singh", "Kamale Wala, PS Sadar Ferozepur", "Main Accused", "11-08-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Bittu Singh s/o Jaspal Singh", "Kamale Wala, PS Sadar Ferozepur", "Co-Accused", "11-08-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Gurpreet Singh s/o Satnam Singh", "Gobindgarh, PS Guruharsahai", "Co-Accused", "11-08-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-177", userId, "177", 2026, "2026-08-10", "PS ANTF SAS Nagar", "City Ferozepur", "21, 29 NDPS Act", "Heavy", "UI", "SI Hardev Singh 800/FZR", "Sh. Satpal Singh PPS", "N.R.", "FSL Pending", "Heroin", 30672, 30, 30642, "Hyundai Verna PB-77-5973", "In PS Malkhana", listOf(
            AccusedPerson("Anshpreet Singh @ Ansh s/o Amrik Singh", "Fish Market Raj Ghat, Ferozepur City", "Main Accused", "11-08-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Akash Singh s/o Kulwinder Singh", "Gulam Pattra, PS Lakho Ke Behram", "Co-Accused", "11-08-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Anmolpreet Singh s/o Swaran Singh", "Kasuri Gate, Ferozepur City", "Co-Accused", "11-08-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-170", userId, "170", 2026, "2026-08-04", "PS ANTF SAS Nagar", "Mamdot", "21, 29 NDPS Act", "Commercial", "UI", "SI Hardev Singh 800/FZR", "Sh. Satpal Singh PPS", "N.R.", "FSL Pending", "Heroin", 303, 10, 293, "Motorcycle Without No.", "In PS Malkhana", listOf(
            AccusedPerson("Anmoldeep Singh @ Anmol s/o Kashmira Singh", "Betu Qadim, PS Mamdot", "Main Accused", "05-08-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Hardeep Singh @ Deepu s/o Jagjeet Singh", "Betu Qadim, PS Mamdot", "Co-Accused", "05-08-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Harmandeep Singh @ Harman s/o Jagjit Singh", "Betu Qadim, PS Mamdot", "Nominated u/s 29 (09-08-2026)", "Pending", "Not Arrested", "-")
        )),
        FirCase("2026-169", userId, "169", 2026, "2026-08-04", "PS ANTF SAS Nagar", "Ferozepur Range", "21 NDPS Act", "Commercial", "UI", "SI Satpal 107/FZR", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin", 1012, 10, 1002, "Hero Splendor Without Plate", "In PS Malkhana", listOf(
            AccusedPerson("Accused (FIR 169/2026)", "Ferozepur Range", "Main Accused", "04-08-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-168", userId, "168", 2026, "2026-08-03", "PS ANTF SAS Nagar", "Ferozepur Range", "21 NDPS Act", "Commercial", "UI", "ASI Dildar Singh 475/Moga", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin", 502, 10, 492, "Royal Enfield PB-30-AC-5896", "In PS Malkhana", listOf(
            AccusedPerson("Accused (FIR 168/2026)", "Ferozepur Range", "Main Accused", "03-08-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-165", userId, "165", 2026, "2026-07-30", "PS ANTF SAS Nagar", "Ferozepur Range", "21 NDPS Act", "Commercial", "UI", "SI Satpal 107/FZR", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin", 381, 10, 371, "Hyundai i20 UP-16-BC-7064", "In PS Malkhana", listOf(
            AccusedPerson("Karanvir Singh @ Karan @ Karanpreet Singh", "Ferozepur Range", "Main Accused", "30-07-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-164", userId, "164", 2026, "2026-07-28", "PS ANTF SAS Nagar", "Ferozepur Range", "21 NDPS Act", "Commercial", "UI", "ASI Daljit Singh 238/Moga", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin", 1050, 10, 1040, "Splendor Plus PB-46-AK-1434", "In PS Malkhana", listOf(
            AccusedPerson("Accused (FIR 164/2026)", "Ferozepur Range", "Main Accused", "28-07-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-163", userId, "163", 2026, "2026-07-27", "PS ANTF SAS Nagar", "Ferozepur Range", "21 NDPS Act", "Commercial", "UI", "SI Hardev Singh 800/FZR", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin", 525, 10, 515, "Motorcycle PB-77-8040", "In PS Malkhana", listOf(
            AccusedPerson("Accused (FIR 163/2026)", "Ferozepur Range", "Main Accused", "27-07-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-155", userId, "155", 2026, "2026-07-15", "PS ANTF SAS Nagar", "Amir Khas Fazilka", "21 NDPS Act", "Heavy", "UI", "SI Hardev Singh 800/FZR", "Sh. Pirthipal Singh PPS", "01-10-2026", "DDC Ready", "Heroin", 12110, 20, 12090, "Hero HF Deluxe Without No.", "In PS Malkhana", listOf(
            AccusedPerson("Jagseer Singh @ Lavi s/o Sona Singh", "Badal Ke Uttar, PS Amir Khas", "Main Accused", "15-07-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-151", userId, "151", 2026, "2026-07-10", "PS ANTF SAS Nagar", "Lopoke Amritsar", "21, 29 NDPS Act", "Heavy", "UI", "ASI Daljit Singh 238/Moga", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin", 2506, 10, 2496, "Swift Car PB-02-AQ-8687", "In PS Malkhana", listOf(
            AccusedPerson("Jagga Singh s/o Baldev Singh", "Sorian, PS Lopoke", "Main Accused", "10-07-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Gurnam Singh @ Gaami s/o Tarsem Singh", "Kotli Dusandi, Amritsar", "Co-Accused", "10-07-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Kulwinder Singh @ Bhakki s/o Tasveer Singh", "Bhagupur Bet, Amritsar", "Nominated u/s 29", "Pending", "Not Arrested", "-")
        )),
        FirCase("2026-148", userId, "148", 2026, "2026-07-04", "PS ANTF SAS Nagar", "Mamdot", "27, 27-A NDPS Act", "Without Recovery", "UI", "ASI Parminder Singh 967/FZR", "Sh. Bhupinder Singh PPS", "N/A", "Drug Money", "Drug Money", 0, 0, 0, "₹3,05,000 Drug Money", "Case Property", listOf(
            AccusedPerson("Judge Singh @ Jaji s/o Teza Singh", "Hazara Singh Wala, PS Mamdot", "Hawala / Drug Money", "05-07-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-142", userId, "142", 2026, "2026-06-24", "PS ANTF SAS Nagar", "Guruharsahai", "21 NDPS Act", "Heavy", "UI", "SI Hardev Singh 800/FZR", "Sh. Pirthipal Singh PPS", "01-10-2026", "DDC Ready", "Heroin", 6076, 20, 6056, "Royal Enfield Bullet PB-74-1019", "In PS Malkhana", listOf(
            AccusedPerson("Balraj Singh @ Baaz s/o Darshan Singh", "Maste Ke, PS Arif Ke", "Main Accused", "24-06-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Sukhwinder Singh @ Sukha s/o Surjeet Singh", "Maste Ke, PS Arif Ke", "Co-Accused", "24-06-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-133", userId, "133", 2026, "2026-06-16", "PS ANTF SAS Nagar", "Sadar Ferozepur", "21, 29 NDPS Act", "Commercial", "UI", "ASI Parminder Singh 967/FZR", "Sh. Bhupinder Singh PPS", "01-10-2026", "DDC Ready", "Heroin", 1404, 10, 1394, "Nil", "N/A", listOf(
            AccusedPerson("Yugraj Singh @ Gori s/o Nirmal Singh", "Pachariyan, PS Sadar Ferozepur", "Main Accused", "17-06-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Gurpreet Singh @ Babbi s/o Sarwan Singh", "Preetam Singh Wala, PS Sadar Ferozepur", "Nominated u/s 29 (27-07-2026)", "Pending", "Not Arrested", "-")
        )),
        FirCase("2026-130", userId, "130", 2026, "2026-06-16", "PS ANTF SAS Nagar", "Talwandi Bhai", "21, 29 NDPS Act", "Commercial", "UT", "ASI Daljit Singh 238/Moga", "Sh. Satpal Singh PPS", "27-11-2026", "DDC Ready", "Heroin", 500, 10, 490, "Nil", "N/A", listOf(
            AccusedPerson("Navpreet Singh s/o Paramjeet Singh", "Attari, Amritsar", "Main Accused", "16-06-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Baljinder Singh s/o Sukhwinder Singh", "Attari, Amritsar", "Co-Accused", "16-06-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Khushmaninder Singh s/o Gurjit Singh", "Delta City, Dehlon Ludhiana", "Nominated u/s 29 (17-06-2026)", "17-06-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-127", userId, "127", 2026, "2026-06-13", "PS ANTF SAS Nagar", "Talwandi Bhai", "18 NDPS Act", "Heavy", "UT", "SI Satpal 107/FZR", "Sh. Bhupinder Singh PPS", "01-10-2026", "DDC Ready", "Opium", 2795, 50, 2745, "2,795g Opium + 1,035g Black Liquid + 485g Powder", "In PS Malkhana", listOf(
            AccusedPerson("Ranjeet Singh @ Rana s/o Surinder Singh", "Kot Vadawa Singh Wala, Amritsar", "Main Accused", "13-06-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-125", userId, "125", 2026, "2026-06-12", "PS ANTF SAS Nagar", "Sadar Ferozepur", "21 NDPS Act", "Heavy", "UI", "SI Hardev Singh 800/FZR", "Sh. Pirthipal Singh PPS", "01-10-2026", "DDC Ready", "Heroin", 3100, 20, 3080, "Nil", "N/A", listOf(
            AccusedPerson("Prem Singh s/o Hakam Singh", "Macchiwara, PS Sadar Ferozepur", "Main Accused", "12-06-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-124", userId, "124", 2026, "2026-06-11", "PS ANTF SAS Nagar", "Dharamkot Moga", "21, 29 NDPS Act", "Heavy", "UT", "ASI Dildar Singh 475/Moga", "Sh. Bhupinder Singh PPS", "27-11-2026", "DDC Ready", "Heroin", 3055, 10, 3045, "Car (Seized)", "In PS Malkhana", listOf(
            AccusedPerson("Davinder Singh @ Ekam s/o Tarsem Singh", "Sangla, PS Dharamkot Moga", "Main Accused", "11-06-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Jaswant Singh @ Jassa @ Love s/o Gurdial Singh", "Manjhli, PS Dharamkot Moga", "Co-Accused", "Pending", "Not Arrested", "-")
        )),
        FirCase("2026-109", userId, "109", 2026, "2026-05-18", "PS ANTF SAS Nagar", "Guruharsahai", "21, 29 NDPS Act", "Commercial", "UT", "SI Hardev Singh 800/FZR", "Sh. Bhupinder Singh PPS", "04-11-2026", "DDC Ready", "Heroin", 1016, 10, 1006, "Nil", "N/A", listOf(
            AccusedPerson("Jarnail Singh @ Jaila s/o Prem Singh", "Thehkalander, PS Sadar Fazilka", "Main Accused", "18-05-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Vakil Rai @ Sarpanch s/o Karnail Singh", "Thehkalander, PS Sadar Fazilka", "Co-Accused", "18-05-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Avtar Singh s/o Resham Singh", "Chak Panje Ke, PS Guruharsahai", "Co-Accused", "15-06-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-108", userId, "108", 2026, "2026-05-18", "PS ANTF SAS Nagar", "Talwandi Bhai", "21/61/85 NDPS Act", "Commercial", "UT", "ASI Dildar Singh 475/Moga", "Sh. Bhupinder Singh PPS", "28-10-2026", "DDC Ready", "Heroin", 1020, 20, 1000, "Activa PB-02-FK-2861", "In PS Malkhana", listOf(
            AccusedPerson("Parsandeep Singh @ Raja s/o Shivinder Singh", "Khairabad, PS Kamboj Amritsar", "Main Accused", "18-05-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-106", userId, "106", 2026, "2026-05-17", "PS ANTF SAS Nagar", "Amir Khas", "21 NDPS Act", "Intermediate", "UI", "SI Satpal 107/FZR", "Sh. Bhupinder Singh PPS", "25-11-2026", "DDC Ready", "Heroin", 104, 10, 94, "Splendor PB-05-AR-2277", "In PS Malkhana", listOf(
            AccusedPerson("Simarjeet Singh @ Lucky s/o Mukhtiar Singh", "Nathu Chisti, PS Amir Khas", "Main Accused", "17-05-2026", "Bail", "Bail (26-06-2026)"),
            AccusedPerson("Sandeep Singh @ Gori s/o Phoola Singh", "Raoke Hithar, PS Mamdot", "Co-Accused", "17-05-2026", "Bail", "Bail (26-06-2026)")
        )),
        FirCase("2026-095", userId, "95", 2026, "2026-05-06", "PS ANTF SAS Nagar", "Patti Tarn Taran", "21-C NDPS Act", "Commercial", "UI", "ASI Dildar Singh 475/Moga", "Sh. Bhupinder Singh PPS", "10-09-2026", "DDC Ready", "Heroin", 1330, 20, 1310, "Nil", "N/A", listOf(
            AccusedPerson("Sitara Singh s/o Ajit Singh", "Chuslewar, PS Sadar Patti", "Nominated (09-06-2026)", "09-06-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-093", userId, "93", 2026, "2026-05-04", "PS ANTF SAS Nagar", "Ferozepur Range", "21, 25, 29 NDPS & 25 Arms Act", "Commercial", "UI", "SI Satpal 107/FZR", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin", 1000, 20, 980, "Arms + Heroin Seized", "Case Property", listOf(
            AccusedPerson("Gurdas Singh", "Ferozepur Range", "Main Accused", "04-05-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Mehakpreet Singh", "Ferozepur Range", "Co-Accused", "04-05-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-063", userId, "63", 2026, "2026-03-31", "PS ANTF SAS Nagar", "Sadar Fazilka", "21-C, 23 NDPS & 25 Arms Act", "Heavy", "UI", "SI Satpal 107/FZR", "Sh. Bhupinder Singh PPS", "09-09-2026", "DDC Ready", "Heroin", 4840, 20, 4820, "Nil", "N/A", listOf(
            AccusedPerson("Balram Singh s/o Karnail Singh", "Ujjan Wali, PS Sadar Fazilka", "Discharged (13-04-2026)", "13-04-2026", "Bail", "Discharged")
        )),
        FirCase("2026-059", userId, "59", 2026, "2026-03-16", "PS ANTF SAS Nagar", "Ferozepur Range", "21, 23, 25, 27-A, 29 NDPS & 25 Arms", "Heavy", "UI", "SI Hardev Singh 800/FZR", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin", 5710, 20, 5690, "Car + ₹16,90,000 Drug Money + Arms", "In PS Malkhana", listOf(
            AccusedPerson("Vicky @ Virk", "Ferozepur Range", "Main Accused", "16-03-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Kuldeep Singh", "Ferozepur Range", "Co-Accused", "16-03-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-041", userId, "41", 2026, "2026-02-26", "PS ANTF SAS Nagar", "Cantt Ferozepur", "21, 27A, 29 NDPS & 7, 7A PC Act", "Without Recovery", "UT", "Insp. Navdeep Kaur 30/FR", "Sh. Gurinderbir Singh SP", "N/A", "Trap / Vigilance", "Drug Money", 0, 0, 0, "₹10,49,500 Cash + Bike", "Case Property", listOf(
            AccusedPerson("Ramesh Kumar s/o Krishan Lal", "Mohkam Khan Wala, PS Kulgarhi", "Nominated u/s 29", "27-07-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Arshdeep Singh @ Toni s/o Ramesh Kumar", "Mohkam Khan Wala, PS Kulgarhi", "FIR Named", "26-02-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Harish Kumar", "Ferozepur", "Co-Accused", "26-02-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-036", userId, "36", 2026, "2026-02-20", "PS ANTF SAS Nagar", "Sadar Ferozepur", "21 NDPS Act", "Commercial", "UT", "SI Satpal 107/FZR", "Sh. Bhupinder Singh PPS", "14-07-2026", "Disposed (22-10-2026)", "Heroin", 503, 20, 0, "Splendor PB-05-AS-4766", "In PS Malkhana", listOf(
            AccusedPerson("Deepak Goria @ Sunny s/o Buta Ram", "Village Luther, PS Sadar FZR", "Rider", "20-02-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Sukhdev Singh @ Sahba s/o Harbans Singh", "Village Haste Ke, PS Sadar FZR", "Pillion / Recovery", "20-02-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-014", userId, "14", 2026, "2026-01-14", "PS ANTF SAS Nagar", "Guruharsahai", "22 NDPS Act", "Commercial", "UI", "SI Chander Shekhar 18/FZK", "Sh. Pirthipal Singh PPS", "30-03-2026", "DDC Ready", "Intoxicant Tablets", 3525, 20, 3505, "3,525 Alprazolam Tablets", "N/A", listOf(
            AccusedPerson("Sandeep Singh @ Deepu s/o Harmeet Singh", "Megha Panjgrai Hithad, Guruharsahai", "Main Accused", "15-01-2026", "Bail", "Bail (21-03-2026)")
        )),
        FirCase("2026-013", userId, "13", 2026, "2026-01-12", "PS ANTF SAS Nagar", "Ferozepur Range", "21, 27-A, 29 NDPS Act", "Heavy", "UI", "ASI Daljit Singh 238/Moga", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "Heroin", 2000, 20, 1980, "₹47,50,000 Drug Money", "Case Property", listOf(
            AccusedPerson("Harpreet Kaur & Rano (3 Accused)", "Ferozepur Range", "Main Accused", "12-01-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2026-008", userId, "8", 2026, "2026-01-08", "PS ANTF SAS Nagar", "Fazilka", "22, 29 NDPS Act", "Commercial", "UI", "SI Chander Shekhar 18/FZK", "Sh. Bhupinder Singh PPS", "N.R.", "FSL Pending", "ICE", 512, 10, 502, "Motorcycle (512g ICE)", "In PS Malkhana", listOf(
            AccusedPerson("Raj Singh @ Raju", "Fazilka", "Main Accused", "08-01-2026", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Nisha Rani", "Fazilka", "Co-Accused", "08-01-2026", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2025-329", userId, "329", 2025, "2025-12-28", "PS ANTF SAS Nagar", "Cantt Ferozepur", "21, 29 NDPS Act", "Commercial", "UT", "ASI Chander Shekhar 18/FZK", "Sh. Pirthipal Singh PPS", "17-02-2026", "Disposed (03-04-2026)", "Heroin", 505, 10, 0, "Activa PB-05-AI-9383", "In PS Malkhana", listOf(
            AccusedPerson("Gurpreet Singh @ Gori s/o Chanan Singh", "Birtalab, Bathinda", "Main Accused", "28-12-2025", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Jobanjeet Singh @ Joban", "Ferozepur", "Co-Accused", "28-12-2025", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2025-302", userId, "302", 2025, "2025-11-21", "PS ANTF SAS Nagar", "Ferozepur Range", "21, 27A, 29 NDPS & 25 Arms", "Heavy", "UT", "SI Hardev Singh 800/FZR", "Sh. Bhupinder Singh PPS", "Received", "Disposed (04-04-2026)", "Heroin", 50014, 40, 0, "03 Cars + ₹20,55,000 Drug Money", "In PS Malkhana", listOf(
            AccusedPerson("Sanjay Gujjar @ Sanjay", "Ferozepur Range", "Main Accused", "21-11-2025", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Sriyans", "Ferozepur Range", "Co-Accused", "21-11-2025", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Gurpreet Singh", "Ferozepur Range", "Absconding", "Pending", "Not Arrested", "-")
        )),
        FirCase("2025-259", userId, "259", 2025, "2025-09-26", "PS ANTF SAS Nagar", "City Zira", "21, 29 NDPS Act", "Heavy", "UT", "SI Satpal 107/FZR", "Sh. Bhupinder Singh PPS", "26-12-2025", "Disposed (DDC)", "Heroin", 4025, 20, 0, "Nil", "N/A", listOf(
            AccusedPerson("Aakashdeep Singh @ Akash s/o Charanjeet Singh", "Mansordeva, PS City Zira", "Main Accused", "26-09-2025", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Sandeep Singh @ Shree Brar s/o Vijay Singh", "Ratol Bet, PS Sadar Zira", "Co-Accused", "26-09-2025", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2025-255", userId, "255", 2025, "2025-09-21", "PS ANTF SAS Nagar", "Guruharsahai", "22 NDPS Act", "Commercial", "UI", "ASI Chander Shekhar 18/FZK", "Sh. Bhupinder Singh PPS", "26-12-2025", "DDC Ready", "Intoxicant Tablets", 1680, 20, 1660, "1,320 Tramadol + 360 Alprazolam Tablets", "N/A", listOf(
            AccusedPerson("Ramandeep Singh s/o Kewal Singh", "Megha Rai Utaar, PS Guruharsahai", "Main Accused", "21-09-2025", "Bail", "On Bail"),
            AccusedPerson("Amandeep Singh s/o Kewal Singh", "Megha Rai Utaar, PS Guruharsahai", "Co-Accused", "Pending", "Not Arrested", "-")
        )),
        FirCase("2025-093", userId, "93", 2025, "2025-04-10", "PS STF Phase-4 Mohali", "Lakho Ke Behram", "21, 29 NDPS Act", "Commercial", "UT", "SI Satpal 107/FZR", "Sh. Pirthipal Singh PPS", "11-07-2025", "Disposed (23-09-2025)", "Heroin", 574, 10, 0, "HF Deluxe PB-77-1260", "On Supardari", listOf(
            AccusedPerson("Kamaljeet Singh @ Kamal s/o Balwinder Singh", "Jauaya Singh Wala, Guruharsahai", "Main Accused", "10-04-2025", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Balwinder Singh s/o Daman Singh", "Jauaya Singh Wala, Guruharsahai", "Co-Accused", "10-04-2025", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2025-068", userId, "68", 2025, "2025-03-09", "PS ANTF SAS Nagar", "Sadar Ferozepur", "21 NDPS Act", "Commercial", "UT", "ASI Daljit Singh 238/Moga", "Sh. Bhupinder Singh PPS", "Received", "Disposed (DDC)", "Heroin", 1500, 20, 0, "Maruti Swift Car", "In PS Malkhana", listOf(
            AccusedPerson("Sandeep Singh @ Sippu s/o Karnail Singh", "Machiwara, PS Sadar Ferozepur", "Main Accused", "09-03-2025", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Lakhwinder Singh @ Nikka s/o Surjit Singh", "Peer Muhammad, PS Makhu", "Co-Accused", "09-03-2025", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2025-067", userId, "67", 2025, "2025-03-08", "PS ANTF SAS Nagar", "Sadar Ferozepur", "21, 23, 29 NDPS Act", "Commercial", "UT", "SI Satpal 107/FZR", "Sh. Bhupinder Singh PPS", "Received", "Disposed (DDC)", "Heroin", 699, 10, 0, "Property Frozen ₹30.74L (CA Confirmed)", "N/A", listOf(
            AccusedPerson("Judge Singh s/o Bhagwan Singh", "Machiwara, PS Sadar Ferozepur", "Main Accused", "08-03-2025", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Joginder Singh @ Jinder s/o Diwan Singh", "Machiwara, PS Sadar Ferozepur", "Co-Accused (House Frozen ₹30.74L)", "08-03-2025", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2025-043", userId, "43", 2025, "2025-02-10", "PS ANTF SAS Nagar", "Sadar Ferozepur", "21 NDPS Act", "Commercial", "UT", "SI Hardeep Singh 484/SMS", "Sh. Bhupinder Singh PPS", "12-03-2025", "Disposed (12-08-2025)", "Heroin", 500, 10, 0, "HF Deluxe PB-77-2645", "On Supardari", listOf(
            AccusedPerson("Sukhwinder Singh @ Dana s/o Nirmal Singh", "Jhuge Hazara Singh Wala, FZR", "Rider", "10-02-2025", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2025-035", userId, "35", 2025, "2025-02-04", "PS ANTF SAS Nagar", "Sadar Ferozepur", "21 NDPS Act", "Commercial", "UT", "SI Satpal 107/FZR", "Sh. Bhupinder Singh PPS", "19-03-2025", "Disposed (12-08-2025)", "Heroin", 509, 10, 0, "Nil", "N/A", listOf(
            AccusedPerson("Sukhchain Singh @ Sonu s/o Gurdeep Singh", "Village Bhakhra, PS Sadar FZR", "Main Accused (Habitual)", "04-02-2025", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2025-025", userId, "25", 2025, "2025-01-22", "PS STF Phase-4 Mohali", "City Ferozepur", "21-C, 22-C NDPS Act", "Commercial", "UT", "SI Satpal 107/FZR", "Sh. Bhupinder Singh PPS", "Received", "Disposed (DDC)", "Intoxicant Tablets", 7100, 30, 0, "7,100 Tablets + 300 Injections", "N/A", listOf(
            AccusedPerson("Gurmukh Kapoor @ Babbu s/o Mulkh Raj", "Krishna Nagri, Ferozepur City", "Main Accused", "22-01-2025", "Jail", "Central Jail Ferozepur"),
            AccusedPerson("Kuldeep Kumar s/o Krishnan Gopal", "Golden Enclave, Ferozepur City", "Co-Accused", "22-01-2025", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2022-026", userId, "26", 2022, "2022-02-01", "PS STF Phase-4 Mohali", "Harike / Sangrur", "21 NDPS Act", "Commercial", "UT", "SI Paramjit Singh", "DSP FZR", "04-05-2022", "Disposed (29-06-2022)", "Heroin", 520, 80, 0, "Hyundai Verna DL-01-CJ-7697 + ₹7,10,000", "In PS Malkhana (Awaiting MSTC)", listOf(
            AccusedPerson("Ranjit Singh @ Rana s/o Maghar Singh", "Munshiwala, Sangrur", "Main Accused", "01-02-2022", "Jail", "Central Jail Ferozepur")
        )),
        FirCase("2021-222", userId, "222", 2021, "2021-12-13", "PS STF Phase-4 Mohali", "Ferozepur", "21 NDPS Act", "Intermediate", "Convicted", "SI Paramjit Singh", "DSP FZR", "29-01-2022", "Disposed (13-04-2022)", "Heroin", 35, 10, 0, "Nil", "N/A", listOf(
            AccusedPerson("Convicted Accused (FIR 222/2021)", "Ferozepur", "Convicted", "13-12-2021", "Jail", "Convicted")
        )),
        FirCase("2020-100", userId, "100", 2020, "2020-08-24", "PS STF Phase-4 Mohali", "Ferozepur", "21-C NDPS Act", "Heavy", "Convicted", "Insp. Jaswinder Singh", "DSP FZR", "23-10-2020", "Disposed (21-06-2021)", "Heroin", 3275, 40, 0, "Nil", "N/A", listOf(
            AccusedPerson("Convicted Accused (FIR 100/2020)", "Ferozepur", "Convicted", "24-08-2020", "Jail", "Convicted")
        )),
        FirCase("2020-067", userId, "67", 2020, "2020-06-07", "PS STF Phase-4 Mohali", "Guruharsahai", "21, 25 NDPS Act", "Commercial", "Convicted", "STF Team", "DSP FZR", "09-09-2020", "Disposed (21-06-2021)", "Heroin", 1000, 40, 0, "Hyundai Accent DL-3C-AB-5922", "In PS Malkhana (Awaiting MSTC)", listOf(
            AccusedPerson("3 Convicted Accused (FIR 67/2020)", "Guruharsahai", "Convicted", "07-06-2020", "Jail", "Convicted")
        )),
        FirCase("2020-027", userId, "27", 2020, "2020-02-11", "PS STF Phase-4 Mohali", "City Ferozepur", "21, 29 NDPS & 25 Arms Act", "Intermediate", "UT", "Insp. Jaswinder Singh", "DSP FZR", "03-04-2020", "Disposed (28-10-2021)", "Heroin", 200, 30, 0, "Activa PB-05-AH-5300", "In PS Malkhana (Awaiting MSTC)", listOf(
            AccusedPerson("Simranjit Singh @ Simmi s/o Iqbal Singh", "Basti Balochan Wali, FZR City", "Main Accused", "11-02-2020", "Bail", "Bail (19-05-2020)"),
            AccusedPerson("Varinder Kumar @ Vinkle s/o Sham Sundar", "Amritsari Gate, FZR City", "Co-Accused", "11-02-2020", "Jail", "Central Jail Ferozepur")
        ))
    )
}
