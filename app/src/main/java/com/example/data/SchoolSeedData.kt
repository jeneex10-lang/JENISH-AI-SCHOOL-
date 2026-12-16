package com.example.data

object SchoolSeedData {

  private val classStudents: Map<Int, List<Pair<String, String>>> =
    mapOf(
      0 to
        listOf(
          "Kavyansh Patel" to "Hiren Patel",
          "Pari Solanki" to "Manoj Solanki",
          "Neev Desai" to "Ketan Desai",
          "Myra Gohil" to "Sanjay Gohil",
          "Reyan Mehta" to "Chirag Mehta",
          "Avni Parmar" to "Yogesh Parmar",
        ),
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

  private val classBasePct: Map<Int, Int> =
    mapOf(0 to 87, 1 to 84, 2 to 81, 3 to 78, 4 to 89, 5 to 86, 6 to 76, 7 to 82, 8 to 88)

  fun buildStudents(): List<StudentEntity> {
    val today = AcademicUtils.todayDateFormatted()
    val result = mutableListOf<StudentEntity>()
    for (classLevel in SchoolConstants.CLASSES) {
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
            lastAttendanceDate = today,
          )
        )
      }
    }
    return result
  }

  private fun buildAttendanceCsv(classLevel: Int, studentIdx: Int): String {
    return (1..26).joinToString(",") { day ->
      val seed = ((classLevel + 1) * 13 + studentIdx * 7 + day * 3) % 19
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
    val now = System.currentTimeMillis()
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

      val examConfigs =
        listOf(
          Triple(ExamType.UNIT_TEST_1, -6, SchoolConstants.DEFAULT_MAX_MARKS),
          Triple(ExamType.UNIT_TEST_2, -1, SchoolConstants.DEFAULT_MAX_MARKS),
          Triple(ExamType.HALF_YEARLY, 4, SchoolConstants.DEFAULT_MAX_MARKS),
        )

      val subjects = SchoolConstants.subjectsForClass(student.classLevel)
      for ((examType, examDelta, maxMarks) in examConfigs) {
        subjects.forEachIndexed { subIdx, subject ->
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
              updatedAtMillis = now,
            )
          )
        }
      }
    }
    return result
  }

  fun buildInitialMarkHistory(
    students: List<StudentEntity>,
    marks: List<MarkEntity>,
  ): List<MarkHistoryEntity> {
    val now = System.currentTimeMillis()
    val todayLabel = AcademicUtils.todayDateFormatted()
    val studentMap = students.associateBy { it.id }
    return marks
      .filter { it.examType == ExamType.HALF_YEARLY.id }
      .take(40)
      .mapIndexed { idx, mark ->
        val st = studentMap[mark.studentId]
        MarkHistoryEntity(
          studentId = mark.studentId,
          studentName = st?.name ?: "Student",
          rollNo = st?.rollNo ?: 1,
          classLevel = mark.classLevel,
          examType = mark.examType,
          subject = mark.subject,
          marksObtained = mark.marksObtained,
          maxMarks = mark.maxMarks,
          updatedBy = "Class Teacher",
          dateLabel = todayLabel,
          createdAtMillis = now - (idx * 60_000L),
        )
      }
  }

  fun buildInitialNotices(): List<NoticeEntity> {
    val now = System.currentTimeMillis()
    val hour = 3_600_000L
    return listOf(
      NoticeEntity(
        title = "Annual Day Cultural Fest 2026",
        message =
          "BARAVALA BAVAL PRI SCHOOL invites all students (Balvatika & Classes 1–8), parents, and teachers to our Annual Day celebration this Saturday at 9:30 AM.",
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
          "Half-Yearly progress cards (out of 80 marks) and attendance reviews will be discussed during PTM on Saturday from 10:00 AM to 1:00 PM.",
        targetClass = null,
        authorName = "School Management",
        authorRole = "Admin",
        category = "PTM",
        createdAtMillis = now - 10 * hour,
        dateLabel = "Yesterday",
      ),
      NoticeEntity(
        title = "Balvatika Drawing & Rhymes Morning",
        message =
          "Balvatika children should bring crayons for tomorrow's Gujarati rhyme & picture coloring activity.",
        targetClass = 0,
        authorName = "Ms. Patel",
        authorRole = "Teacher",
        category = "Academic",
        createdAtMillis = now - 12 * hour,
        dateLabel = "Yesterday",
      ),
      NoticeEntity(
        title = "Class 1 Gujarati & Ganit Activity",
        message =
          "Students of Class 1 are requested to bring their Gujarati primer and Ganit counting beads tomorrow.",
        targetClass = 1,
        authorName = "Ms. Patel",
        authorRole = "Teacher",
        category = "Academic",
        createdAtMillis = now - 14 * hour,
        dateLabel = "2 days ago",
      ),
      NoticeEntity(
        title = "Class 2 Ganit Table Practice",
        message = "Practice tables 1 to 10 in your Ganit notebook for Friday's oral quiz.",
        targetClass = 2,
        authorName = "Mr. Gohil",
        authorRole = "Teacher",
        category = "Academic",
        createdAtMillis = now - 18 * hour,
        dateLabel = "2 days ago",
      ),
      NoticeEntity(
        title = "Class 3 Paryavaran Nature Diary",
        message =
          "Class 3 will observe medicinal plants in the campus garden during Paryavaran period.",
        targetClass = 3,
        authorName = "Ms. Bhatt",
        authorRole = "Teacher",
        category = "Academic",
        createdAtMillis = now - 22 * hour,
        dateLabel = "3 days ago",
      ),
      NoticeEntity(
        title = "Class 4 Paryavaran & Hindi Chart",
        message =
          "Submit your Paryavaran water conservation chart and Hindi poem recitation by Thursday.",
        targetClass = 4,
        authorName = "Ms. Patel",
        authorRole = "Teacher",
        category = "Academic",
        createdAtMillis = now - 24 * hour,
        dateLabel = "3 days ago",
      ),
      NoticeEntity(
        title = "Class 5 Ganit & English Revision",
        message =
          "Practice worksheet for Ganit fractions and English grammar is scheduled tomorrow.",
        targetClass = 5,
        authorName = "Mr. Sharma",
        authorRole = "Teacher",
        category = "Academic",
        createdAtMillis = now - 28 * hour,
        dateLabel = "3 days ago",
      ),
      NoticeEntity(
        title = "Class 6 Sanskrit & Social Science Lab",
        message =
          "Class 6 will practice Sanskrit shloka chanting and Social Science India map work.",
        targetClass = 6,
        authorName = "Ms. Doshi",
        authorRole = "Teacher",
        category = "Academic",
        createdAtMillis = now - 32 * hour,
        dateLabel = "4 days ago",
      ),
      NoticeEntity(
        title = "Class 7 Social Science & Science Quiz",
        message =
          "Prepare Chapter 4 of Social Science and Science for the 80-mark practice review.",
        targetClass = 7,
        authorName = "Mr. Chaudhary",
        authorRole = "Teacher",
        category = "Academic",
        createdAtMillis = now - 36 * hour,
        dateLabel = "4 days ago",
      ),
      NoticeEntity(
        title = "Class 8 Sanskrit & Scholarship Mock",
        message =
          "Class 8 students have a Sanskrit grammar & Ganit merit practice test tomorrow at 8:30 AM.",
        targetClass = 8,
        authorName = "Mr. Gajjar",
        authorRole = "Teacher",
        category = "Academic",
        createdAtMillis = now - 40 * hour,
        dateLabel = "5 days ago",
      ),
    )
  }

  fun buildInitialTeachers(): List<TeacherEntity> {
    val now = System.currentTimeMillis()
    return listOf(
      TeacherEntity(
        username = "Ms. Patel",
        assignedClass = 4,
        customPassword = null,
        createdAtMillis = now,
      )
    )
  }
}
