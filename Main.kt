open class VolunteerHub {
    var people = mutableListOf<Person>()
    var openTickets = mutableListOf<HelpTicket>()
    var archive = mutableListOf<HelpTicket>()
    val knownCategories = mutableSetOf(
        "General", "Food", "Transport", "Medical", "Education", "Tech"
    )


    private var nextPersonId = 1
    private var nextTicketId = 1


    fun generatePersonId(): Int = nextPersonId++
    fun generateTicketId(): Int = nextTicketId++


    fun checkOpenTicketId(id: Int): Boolean = openTickets.any { it.id == id }
    fun checkAnyTicketId(id: Int): Boolean = openTickets.any { it.id == id } || archive.any { it.id == id }


    fun findOpenTicketById(id: Int): HelpTicket? = openTickets.find { it.id == id }
    fun findAnyTicketById(id: Int): HelpTicket? = openTickets.find { it.id == id } ?: archive.find { it.id == id }


    fun addPerson(name: String, isVolunteer: Boolean): Person {
        val id = generatePersonId()
        val p: Person = if (isVolunteer) Volunteer(id, name) else Needy(id, name)
        people.add(p)
        println("Person added – ID: $id, Name: $name, Type: ${if (isVolunteer) "Volunteer" else "Needy"}")
        return p
    }


    fun loginOrRegister(name: String, asVolunteer: Boolean): Person {
        val existing = people.find {
            it.name.equals(name.trim(), ignoreCase = true) && it.isVolunteer == asVolunteer
        }
        if (existing != null) {
            println("Welcome back, ${existing.name} (ID: ${existing.id})")
            return existing
        }
        return addPerson(name.trim(), asVolunteer)
    }


    fun createTicket(owner: Needy, description: String, category: String): HelpTicket? {
        val cat = category.trim()
        if (cat !in knownCategories) {
            println("Invalid category! Choose from: ${knownCategories.joinToString()}")
            return null
        }
        val id = generateTicketId()
        val ticket = HelpTicket(id, owner, description.trim(), category = cat)
        openTickets.add(ticket)
        owner.myRequests.add(ticket)
        println("Ticket #${ticket.id} created – $description")
        return ticket
    }


    fun volunteerTakes(ticketId: Int, volunteer: Volunteer, comment: String): Boolean {
        val ticket = findOpenTicketById(ticketId) ?: return false
        if (ticket.status != TicketStatus.Open) {
            println("Ticket is not open.")
            return false
        }
        ticket.assignedTo = volunteer
        ticket.status = TicketStatus.InProgress
        ticket.comments.add("$comment – ${volunteer.name}")
        volunteer.finishedTickets.add(ticket)
        println("Volunteer ${volunteer.name} took ticket #$ticketId")
        return true
    }


    fun addCommentByOwner(ticketId: Int, owner: Needy, comment: String): Boolean {
        val ticket = findOpenTicketById(ticketId) ?: return false
        if (ticket.owner !== owner) {
            println("Not your ticket.")
            return false
        }
        ticket.comments.add("$comment – ${owner.name} (owner)")
        println("Comment added.")
        return true
    }


    fun addCommentByVolunteer(ticketId: Int, volunteer: Volunteer, comment: String): Boolean {
        val ticket = findOpenTicketById(ticketId) ?: return false
        if (ticket.assignedTo !== volunteer || ticket.status != TicketStatus.InProgress) {
            println("You are not assigned to this ticket or it's not in progress.")
            return false
        }
        ticket.comments.add("$comment – ${volunteer.name}")
        println("Update added.")
        return true
    }


    fun finishTicket(ticketId: Int, owner: Needy, rating: Int): Boolean {
        val ticket = findOpenTicketById(ticketId) ?: return false
        if (ticket.owner !== owner || ticket.status != TicketStatus.InProgress || ticket.assignedTo == null) {
            println("Cannot finish: not your ticket, not in progress, or no volunteer assigned.")
            return false
        }
        ticket.status = TicketStatus.Completed
        ticket.assignedTo!!.addRating(rating)
        openTickets.remove(ticket)
        archive.add(ticket)
        println("Ticket #$ticketId completed – rating $rating given.")
        return true
    }


    fun printOpenTickets() {
        if (openTickets.isEmpty()) {
            println("No open tickets.")
            return
        }
        println("=== Open tickets ===")
        for (t in openTickets) {
            val status = if (t.status == TicketStatus.InProgress) "In Progress (${t.assignedTo?.name})" else t.status
            println("ID: ${t.id} | Owner: ${t.owner.name} | Desc: ${t.description} | Cat: ${t.category} | Status: $status")
        }
    }


    fun printArchive() {
        if (archive.isEmpty()) {
            println("Archive is empty.")
            return
        }
        println("=== Archive ===")
        for (t in archive) {
            val helper = t.assignedTo?.name ?: "None"
            val lastRating = t.assignedTo?.ratings?.lastOrNull() ?: "-"
            println("ID: ${t.id} | Desc: ${t.description} | Helper: $helper | Rating: $lastRating")
        }
    }


    fun printTopVolunteers() {
        val vols = people.filterIsInstance<Volunteer>().sortedByDescending { it.averageRating() }
        if (vols.isEmpty()) {
            println("No volunteers yet.")
            return
        }
        println("=== Top volunteers ===")
        vols.forEachIndexed { i, v ->
            println("${i + 1}. ${v.name} – avg rating ${v.averageRating()}")
        }
    }


    fun searchTickets(keyword: String) {
        val kw = keyword.trim().lowercase()
        val results = openTickets.filter {
            it.description.lowercase().contains(kw) || it.category.lowercase().contains(kw)
        }
        if (results.isEmpty()) {
            println("No tickets contain \"$keyword\".")
            return
        }
        println("=== Search results ===")
        results.forEach { println("ID: ${it.id} | ${it.description} | Cat: ${it.category}") }
    }


    fun filterTicketsByCategory(cat: String) {
        val c = cat.trim()
        val results = openTickets.filter { it.category.equals(c, ignoreCase = true) }
        if (results.isEmpty()) {
            println("No tickets in category \"$c\".")
            return
        }
        println("=== Tickets in \"$c\" ===")
        results.forEach { println("ID: ${it.id} | ${it.description}") }
    }


    fun printTicketComments(ticketId: Int) {
        val ticket = findAnyTicketById(ticketId) ?: run {
            println("Ticket not found.")
            return
        }
        if (ticket.comments.isEmpty()) {
            println("No comments on ticket #$ticketId.")
            return
        }
        println("=== Comments on ticket #$ticketId ===")
        ticket.comments.forEach { println(it) }
    }
}


open class Person(val id: Int, val name: String, val isVolunteer: Boolean) {
    open fun showProfile() {
        println("ID: $id | Name: $name | Type: ${if (isVolunteer) "Volunteer" else "Needy"}")
    }
}


class Needy(id: Int, name: String) : Person(id, name, false) {
    val myRequests = mutableListOf<HelpTicket>()
    override fun showProfile() {
        println("Needy – $name (ID $id) • Requests: ${myRequests.size}")
    }
}


interface CanBeRated {
    val ratings: List<Int>
    fun addRating(score: Int)
    fun averageRating(): Double
}


class Volunteer(id: Int, name: String) : Person(id, name, true), CanBeRated {
    private val _ratings = mutableListOf<Int>()
    override val ratings: List<Int> get() = _ratings.toList()
    val finishedTickets = mutableListOf<HelpTicket>()


    override fun addRating(score: Int) {
        if (score in 1..10) _ratings.add(score)
        else println("Rating must be 1-10")
    }


    override fun averageRating(): Double =
        if (_ratings.isEmpty()) 0.0 else _ratings.average()


    override fun showProfile() {
        println("Volunteer – $name (ID $id) • Avg rating: ${averageRating()} • Helped: ${finishedTickets.size}")
    }
}


data class HelpTicket(
    val id: Int,
    val owner: Needy,
    val description: String,
    var status: TicketStatus = TicketStatus.Open,
    var assignedTo: Volunteer? = null,
    val comments: MutableList<String> = mutableListOf(),
    val category: String = "General"
)


enum class TicketStatus { Open, InProgress, Completed }


fun main() {
    val hub = VolunteerHub()


    var currentUser: Person? = null


    while (true) {
        println("\n=== Volunteer Hub ===")


        if (currentUser == null) {
            println("1. Log in / Register")
            println("2. Exit")
            print("Choice: ")
            when (readLine()?.trim() ?: "") {
                "1" -> {
                    print("Your name: ")
                    val name = readLine()?.trim() ?: ""
                    if (name.isBlank()) { println("Name cannot be empty!"); continue }
                    print("Volunteer? (y/n): ")
                    val yes = readLine()?.trim()?.lowercase() == "y"
                    currentUser = hub.loginOrRegister(name, yes)
                }
                "2" -> {
                    println("Goodbye!")
                    return
                }
                else -> println("Invalid choice!")
            }
        } else {
            println("Logged in: ${currentUser.name} (ID: ${currentUser.id}) – ${if (currentUser.isVolunteer) "Volunteer" else "Needy"}")


            if (currentUser.isVolunteer) {
                println("V1. Browse open requests")
                println("V2. Take a request")
                println("V3. Add comment to active help")
                println("V4. View ticket comments")
            } else {
                println("N1. Post help request")
                println("N2. Add comment to my request")
                println("N3. Finish & rate volunteer")
                println("N4. View ticket comments")
            }


            println("4. View archive")
            println("5. Leaderboard")
            println("6. Search tickets")
            println("7. Filter by category")
            println("8. My profile")
            println("9. Log out")
            println("0. Exit")


            print("Choice: ")
            val choice = readLine()?.trim() ?: ""


            when (choice) {
                "V1" -> if (currentUser.isVolunteer) hub.printOpenTickets() else println("Not a volunteer!")
                "V2" -> if (currentUser.isVolunteer) {
                    print("Ticket ID: ")
                    val id = readLine()?.trim()?.toIntOrNull()
                    if (id == null || !hub.checkOpenTicketId(id)) {
                        println("Ticket not open or not found!")
                    } else {
                        print("Your comment: ")
                        val com = readLine()?.trim() ?: ""
                        if (com.isBlank()) println("Comment cannot be empty!")
                        else hub.volunteerTakes(id, currentUser as Volunteer, com)
                    }
                } else println("Not a volunteer!")


                "V3" -> if (currentUser.isVolunteer) {
                    print("Ticket ID: ")
                    val id = readLine()?.trim()?.toIntOrNull()
                    if (id == null || !hub.checkAnyTicketId(id)) {
                        println("Ticket not found!")
                    } else {
                        print("Update comment: ")
                        val com = readLine()?.trim() ?: ""
                        if (com.isBlank()) println("Comment cannot be empty!")
                        else hub.addCommentByVolunteer(id, currentUser as Volunteer, com)
                    }
                } else println("Not a volunteer!")


                "V4" -> if (currentUser.isVolunteer) {
                    print("Ticket ID: ")
                    val id = readLine()?.trim()?.toIntOrNull() ?: return
                    hub.printTicketComments(id)
                } else println("Not a volunteer!")


                "N1" -> if (!currentUser.isVolunteer) {
                    print("Description: ")
                    val desc = readLine()?.trim() ?: ""
                    if (desc.isBlank()) { println("Description cannot be empty!"); continue }
                    print("Category (${hub.knownCategories.joinToString()}): ")
                    val cat = readLine()?.trim() ?: ""
                    hub.createTicket(currentUser as Needy, desc, cat)
                } else println("Not a needy!")


                "N2" -> if (!currentUser.isVolunteer) {
                    print("Ticket ID: ")
                    val id = readLine()?.trim()?.toIntOrNull()
                    if (id == null || !hub.checkAnyTicketId(id)) {
                        println("Invalid or unknown ticket ID!")
                    } else {
                        print("Comment: ")
                        val com = readLine()?.trim() ?: ""
                        if (com.isBlank()) println("Comment cannot be empty!")
                        else hub.addCommentByOwner(id, currentUser as Needy, com)
                    }
                } else println("Not a needy!")


                "N3" -> if (!currentUser.isVolunteer) {
                    print("Ticket ID: ")
                    val id = readLine()?.trim()?.toIntOrNull()
                    if (id == null || !hub.checkAnyTicketId(id)) {
                        println("Invalid or unknown ticket ID!")
                    } else {
                        print("Rating (1-10): ")
                        val rating = readLine()?.trim()?.toIntOrNull()
                        if (rating == null || rating !in 1..10) {
                            println("Rating must be 1-10!")
                        } else {
                            hub.finishTicket(id, currentUser as Needy, rating)
                        }
                    }
                } else println("Not a needy!")


                "N4" -> if (!currentUser.isVolunteer) {
                    print("Ticket ID: ")
                    val id = readLine()?.trim()?.toIntOrNull() ?: return
                    hub.printTicketComments(id)
                } else println("Not a needy!")


                "4" -> hub.printArchive()
                "5" -> hub.printTopVolunteers()
                "6" -> {
                    print("Keyword: ")
                    val kw = readLine()?.trim() ?: ""
                    hub.searchTickets(kw)
                }
                "7" -> {
                    print("Category: ")
                    val cat = readLine()?.trim() ?: ""
                    hub.filterTicketsByCategory(cat)
                }
                "8" -> currentUser.showProfile()
                "9" -> {
                    println("Logged out.")
                    currentUser = null
                }
                "0" -> {
                    println("Goodbye!")
                    return
                }
                else -> println("Invalid choice!")
            }
        }
    }
}
