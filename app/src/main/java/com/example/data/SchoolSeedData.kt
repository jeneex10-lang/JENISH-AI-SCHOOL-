package com.example.data

object SchoolSeedData {

  private val classStudents: Map<Int, List<Pair<String, String>>> =
    mapOf(
      1 to
        listOf(
          "Aarav Patel" to "Ramesh Patel",
          "Diya Shah" to "Kiran Shah",
          "Vihaan Desai" to "Nilesh Desai",
          "Ananya Joshi" to "Prakash Joshi",
          "Reyansh Mehta" to "Suresh Mehta",
          "Kavya Parmar" to "Hitesh Parmar",
        ),
      2 to
        listOf(
          "Devansh Gohil" to "Mahesh Gohil",
          "Prisha Jadeja" to "Rajesh Jadeja",
          "Kabir Solanki" to "Dinesh Solanki",
          "Meera Pandya" to "Ashish Pandya",
          "Rudra Chauhan" to "Bhavesh Chauhan",
          "Nitya Trivedi" to "Harish Trivedi",
        ),
      3 to
        listOf(
          "Arjun Vaghela" to "Bharat Vaghela",
          "Saanvi Makwana" to "Jayesh Makwana",
          "Vivaan Bhatt" to "Paresh Bhatt",
          "Aadhya Rana" to "Vipul Rana",
          "Ishaan Rathod" to "Kamlesh Rathod",
          "Ira Dave" to "Chetan Dave",
        ),
      4 to
        listOf(
          "Jenish Padaya" to "Mukesh Padaya",
          "Tanvi Barot" to "Nitin Barot",
          "Krish Modi" to "Sanjay Modi",
          "Riya Prajapati" to "Rakesh Prajapati",
          "Yug Thakor" to "Haresh Thakor",
          "Mahi Chavda" to "Vinod Chavda",
        ),
      5 to
        listOf(
          "Aarav Sharma" to "Deepak Sharma",
          "Nandini Patel" to "Alpesh Patel",
          "Rohan Kothari" to "Jignesh Kothari",
          "Zoya Mansuri" to "Imran Mansuri",
          "Harshil Zala" to "Pravin Zala",
          "Pari Nayak" to "Kishor Nayak",
        ),
      6 to
        listOf(
          "Manan Doshi" to "Pankaj Doshi",
          "Khushi Panchal" to "Gaurav Panchal",
          "Neel Soni" to "Tushar Soni",
          "Bhumi Dabhi" to "Lalit Dabhi",
          "Samarth Acharya" to "Yogesh Acharya",
          "Hetal Parmar" to "Naresh Parmar",
        ),
      7 to
        listOf(
          "Parth Chaudhary" to "Babu Chaudhary",
          "Jahnvi Vasava" to "Kantilal Vasava",
          "Omkar Darji" to "Shailesh Darji",
          "Shruti Tailor" to "Manish Tailor",
          "Kushal Rajput" to "Vikram Rajput",
          "Vanshika Shukla" to "Anil Shukla",
        ),
      8 to
        listOf(
          "Dhruv Bharwad" to "Govind Bharwad",
          "Palak Rabari" to "Naran Rabari",
          "Meet Gajjar" to "Hemant Gajjar",
          "Krupa Mistry" to "Dilip Mistry",
          "Tirth Brahmbhatt" to "Ajay Brahmbhatt",
          "Heer Upadhyay" to "Ketan Upadhyay",
        ),
    )

  // Base academic tendency per class so C1..C8 chart shows distinct, realistic performance
  private val classBasePct: Map<Int, Int> =
    mapOf(1 to 84, 2 to 81, 3 to 78, 4 to 89, 5 to 86, 6 to 76, 7 to 82, 8 to 88)

  fun buildStudents(): List<StudentEntity> {
    val result = mutableListOf<StudentEntity>()
    for (classLevel in 1..8) {
      val roster = classStudents[classLevel].orEmpty()
      roster.forEachIndexed { idx, (studentName, parentName) ->
        val rollNo = idx + 1
        val history = buildAttendanceCsv(classLevel, idx)
        val presentToday = history.split(",").lastOrNull() == "P"
        result.add(
          StudentEntity(
            name = studentName,
            rollNo = rollNo,
            classLevel = classLevel,
            parentName = parentName,
            isPresentToday = presentToday,
            attendanceHistoryCsv = history,
          )
        )
      }
    }
    return result
  }

  private fun buildAttendanceCsv(classLevel: Int, studentIdx: Int): String {
    // 26 school days in month
    return (1..26)
      .joinToString(",") { day ->
        val seed = (classLevel * 13 + studentIdx * 7 + day * 3) % 19
        val isAbsent =
          when {
            studentIdx == 4 && (day == 6 || day == 14 || day == 21 || day == 26) -> true
            seed == 0 || (seed == 5 && day % 2 == 0) -> true
            else -> false
          }
        if (isAbsent) "A" else "P"
      }
  }

  fun buildMarksForStudents(insertedStudents: List<StudentEntity>): List<MarkEntity> {
    val result = mutableListOf<MarkEntity>()
    for (student in insertedStudents) {
      val basePct = classBasePct[student.classLevel] ?: 80
      val studentOffset =
        when (student.rollNo) {
          1 -> 5
          2 -> 2
          3 -> -2
          4 -> 4
          5 -> -8
          else -> 0
        }

      // Unit Test 1 (out of 50), Unit Test 2 (out of 50), Half-Yearly (out of 100)
      // Shows steady positive growth across exams
      val examConfigs =
        listOf(
          Triple(ExamType.UNIT_TEST_1, -6, 50),
          Triple(ExamType.UNIT_TEST_2, -1, 50),
          Triple(ExamType.HALF_YEARLY, 4, 100),
        )

      for ((examType, examDelta, maxMarks) in examConfigs) {
        SchoolConstants.SUBJECTS.forEachIndexed { subIdx, subject ->
          val subjectDelta = ((student.rollNo + subIdx * 2 + student.classLevel) % 9) - 4
          val targetPct = (basePct + studentOffset + examDelta + subjectDelta).coerceIn(52, 98)
          val obtained = ((targetPct * maxMarks) / 100f).toInt().coerceIn(0, maxMarks)
          result.add(
            MarkEntity(
              studentId = student.id,
              classLevel = student.classLevel,
              examType = examType.id,
              subject = subject,
              marksObtained = obtained,
              maxMarks = maxMarks,
            )
          )
        }
      }
    }
    return result
  }

  fun buildInitialNotices(): List<NoticeEntity> {
    val now = System.currentTimeMillis()
    val hour = 3_600_000L
    return listOf(
      NoticeEntity(
        title = "Annual Day Cultural Fest 2026",
        message =
          "BARAVALA BAVAL PRI SCHOOL invites all students, parents, and teachers to our Annual Day celebration this Saturday at 9:30 AM in the Main Assembly Ground. Costumes and stage timings have been shared with class teachers.",
        targetClass = null,
        authorName = "Principal Desk",
        authorRole = "Admin",
        category = "Event",
        createdAtMillis = now - 2 * hour,
        dateLabel = "Today",
      ),
      NoticeEntity(
        title = "Upcoming Parent-Teacher Meeting (PTM)",
        message =
          "Half-Yearly progress cards and attendance reviews will be discussed during the PTM on Saturday from 10:00 AM to 1:00 PM across Classes 1 to 8.",
        targetClass = null,
        authorName = "School Management",
        authorRole = "Admin",
        category = "PTM",
        createdAtMillis = now - 10 * hour,
        dateLabel = "Yesterday",
      ),
      NoticeEntity(
        title = "Class 1 Storybooks & Phonics Week",
        message =
          "Students of Class 1 are requested to bring their Gujarati and English picture storybooks tomorrow for the morning reading circle.",
        targetClass = 1,
        authorName = "Ms. Patel",
        authorRole = "Teacher",
        category = "Academic",
        createdAtMillis = now - 14 * hour,
        dateLabel = "2 days ago",
      ),
      NoticeEntity(
        title = "Class 2 Maths Flashcard Activity",
        message =
          "Bring colored index cards for our addition and multiplication table relay game during the 3rd period.",
        targetClass = 2,
        authorName = "Mr. Gohil",
        authorRole = "Teacher",
        category = "Academic",
        createdAtMillis = now - 18 * hour,
        dateLabel = "2 days ago",
      ),
      NoticeEntity(
        title = "Class 3 Nature Walk Notebook",
        message =
          "Class 3 will visit the school herbal garden during Science period. Please carry your observation diary.",
        targetClass = 3,
        authorName = "Ms. Bhatt",
        authorRole = "Teacher",
        category = "Academic",
        createdAtMillis = now - 22 * hour,
        dateLabel = "3 days ago",
      ),
      NoticeEntity(
        title = "Class 4 Science Model Exhibition Prep",
        message =
          "All Class 4 groups must submit their solar system and water cycle chart labels by Thursday afternoon.",
        targetClass = 4,
        authorName = "Ms. Patel",
        authorRole = "Teacher",
        category = "Academic",
        createdAtMillis = now - 24 * hour,
        dateLabel = "3 days ago",
      ),
      NoticeEntity(
        title = "Class 5 Unit Test Revision Sheet",
        message =
          "Practice worksheet for Maths (Fractions & Decimals) and Gujarati grammar has been distributed. Complete exercises 1 to 5.",
        targetClass = 5,
        authorName = "Mr. Sharma",
        authorRole = "Teacher",
        category = "Academic",
        createdAtMillis = now - 28 * hour,
        dateLabel = "3 days ago",
      ),
      NoticeEntity(
        title = "Class 6 Computer & AI Lab Session",
        message =
          "Class 6 students will attend the introductory smart-learning lab session in Room 4 after recess.",
        targetClass = 6,
        authorName = "Ms. Doshi",
        authorRole = "Teacher",
        category = "Academic",
        createdAtMillis = now - 32 * hour,
        dateLabel = "4 days ago",
      ),
      NoticeEntity(
        title = "Class 7 Social Studies Map Project",
        message =
          "Submit your Gujarat & India river map outline file on Friday morning for internal assessment marks.",
        targetClass = 7,
        authorName = "Mr. Chaudhary",
        authorRole = "Teacher",
        category = "Academic",
        createdAtMillis = now - 36 * hour,
        dateLabel = "4 days ago",
      ),
      NoticeEntity(
        title = "Class 8 Scholarship Mock Quiz",
        message =
          "Class 8 students preparing for the NMMS & primary merit test will have a 30-minute practice quiz tomorrow at 8:30 AM.",
        targetClass = 8,
        authorName = "Mr. Gajjar",
        authorRole = "Teacher",
        category = "Academic",
        createdAtMillis = now - 40 * hour,
        dateLabel = "5 days ago",
      ),
    )
  }
}
