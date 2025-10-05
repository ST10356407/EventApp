package com.example.eventplanner

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.example.eventplanner.databinding.ActivityMainBinding
import com.example.eventplanner.models.Budget
import com.example.eventplanner.models.Event
import com.example.eventplanner.models.Guest
import com.example.eventplanner.models.ItineraryItem
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var db: FirebaseFirestore
    private val auth = FirebaseAuth.getInstance()

    companion object {
        private const val TAG = "MainActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)

        db = FirebaseFirestore.getInstance()

        setupWindowInsets()
        setupNavigation()
        setupClickListeners()
    }

    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun setupNavigation() {
        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController

        appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.navigation_dashboard,
                R.id.navigation_events,
                R.id.navigation_itinerary,
                R.id.navigation_guests,
                R.id.navigation_budget,
                R.id.navigation_map,
                R.id.navigation_chat
            ),
            binding.drawerLayout
        )

        setupActionBarWithNavController(navController, appBarConfiguration)
        binding.navView.setupWithNavController(navController)

        binding.navView.setNavigationItemSelectedListener { menuItem ->
            try {
                navController.navigate(menuItem.itemId)
            } catch (e: IllegalArgumentException) {
                Log.e(TAG, "Navigation error", e)
            }
            binding.drawerLayout.closeDrawers()
            true
        }
    }

    private fun setupClickListeners() {
        binding.btnSettings.setOnClickListener {
            Snackbar.make(binding.root, "Settings coming soon!", Snackbar.LENGTH_SHORT).show()
        }
    }

    // ------------------- Guest Dialog -------------------
    interface GuestDialogListener { fun onGuestCreated(guest: Guest) }
    fun showGuestDialog(listener: GuestDialogListener) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_guest_creator, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.show()
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        val etFirstName = dialogView.findViewById<TextInputEditText>(R.id.et_first_name)
        val etLastName = dialogView.findViewById<TextInputEditText>(R.id.et_last_name)
        val etEmail = dialogView.findViewById<TextInputEditText>(R.id.et_email)
        val etPhone = dialogView.findViewById<TextInputEditText>(R.id.et_phone)
        val etPlusOne = dialogView.findViewById<TextInputEditText>(R.id.et_plus_one)
        val etDietary = dialogView.findViewById<TextInputEditText>(R.id.et_dietary_restrictions)
        val guestTypeSpinner = dialogView.findViewById<MaterialAutoCompleteTextView>(R.id.spinner_guest_type)

        val guestTypes = arrayOf("Family", "Friend", "Colleague", "Business Contact", "VIP Guest", "Media", "Other")
        guestTypeSpinner?.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, guestTypes))

        dialogView.findViewById<View>(R.id.btn_create)?.setOnClickListener {
            try {
                val guest = Guest(
                    firstName = etFirstName?.text.toString().ifBlank { "Unknown" },
                    lastName = etLastName?.text.toString().ifBlank { "Unknown" },
                    email = etEmail?.text.toString().ifBlank { "unknown@example.com" },
                    phone = etPhone?.text.toString().ifBlank { "0000000000" },
                    guestType = guestTypeSpinner?.text.toString().ifBlank { "Other" },
                    plusOne = etPlusOne?.text.toString().ifBlank { "None" },
                    dietaryRestrictions = etDietary?.text.toString().ifBlank { "None" },
                    status = "pending"
                )
                saveGuestToFirebase(guest)
                listener.onGuestCreated(guest)
                dialog.dismiss()
            } catch (e: Exception) {
                Log.e(TAG, "Error creating guest", e)
                Toast.makeText(this, "Failed to create guest: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }

        dialogView.findViewById<View>(R.id.btn_cancel)?.setOnClickListener { dialog.dismiss() }
        dialogView.findViewById<View>(R.id.btn_close)?.setOnClickListener { dialog.dismiss() }
    }

    private fun saveGuestToFirebase(guest: Guest) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "Not signed in. Guest not saved.", Toast.LENGTH_SHORT).show()
            return
        }
        val uid = currentUser.uid
        val docRef = db.collection("guests").document(uid).collection("myGuests").document()
        guest.id = docRef.id
        docRef.set(guest)
            .addOnSuccessListener { Toast.makeText(this, "Guest saved!", Toast.LENGTH_SHORT).show() }
            .addOnFailureListener { e ->
                Log.e(TAG, "saveGuestToFirebase failed", e)
                Toast.makeText(this, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // ------------------- Event Dialog -------------------
    interface EventDialogListener { fun onEventCreated(event: Event) }
    fun showEventDialog(listener: EventDialogListener) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_event_creator, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.show()
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        val etTitle = dialogView.findViewById<TextInputEditText>(R.id.et_title)
        val etDescription = dialogView.findViewById<TextInputEditText>(R.id.et_description)
        val etLocation = dialogView.findViewById<TextInputEditText>(R.id.et_location)
        val etStartDate = dialogView.findViewById<TextInputEditText>(R.id.et_start_date)
        val etEndDate = dialogView.findViewById<TextInputEditText>(R.id.et_end_date)
        val etBudget = dialogView.findViewById<TextInputEditText>(R.id.et_budget)
        val eventTypeSpinner = dialogView.findViewById<MaterialAutoCompleteTextView>(R.id.spinnerEventType)
        val etCustomCategory = dialogView.findViewById<TextInputEditText>(R.id.editCustomCategory)

        val eventTypes = arrayOf("Birthday", "Wedding", "Conference", "Party", "Meeting", "Other")
        eventTypeSpinner?.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, eventTypes))

        dialogView.findViewById<View>(R.id.btn_create)?.setOnClickListener {
            try {
                val event = Event(
                    type = eventTypeSpinner?.text.toString().ifBlank { "Other" },
                    customCategory = etCustomCategory?.text.toString().ifBlank { "" },
                    title = etTitle?.text.toString().ifBlank { "Untitled Event" },
                    description = etDescription?.text.toString().ifBlank { "" },
                    location = etLocation?.text.toString().ifBlank { "" },
                    startDate = etStartDate?.text.toString().ifBlank { "" },
                    endDate = etEndDate?.text.toString().ifBlank { "" },
                    budget = etBudget?.text.toString().ifBlank { "0" }
                )
                saveEventToFirebase(event)
                listener.onEventCreated(event)
                dialog.dismiss()
            } catch (e: Exception) {
                Log.e(TAG, "Error creating event", e)
                Toast.makeText(this, "Failed to create event: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }

        dialogView.findViewById<View>(R.id.btn_cancel)?.setOnClickListener { dialog.dismiss() }
        dialogView.findViewById<View>(R.id.btn_close)?.setOnClickListener { dialog.dismiss() }
    }

    private fun saveEventToFirebase(event: Event) {
        try {
            val database = FirebaseDatabase.getInstance()
            val eventsRef = database.getReference("events")
            val newEventRef = eventsRef.push()
            event.id = newEventRef.key ?: ""
            newEventRef.setValue(event)
                .addOnSuccessListener { Toast.makeText(this, "Event created!", Toast.LENGTH_SHORT).show() }
                .addOnFailureListener { e ->
                    Log.e(TAG, "saveEventToFirebase failed", e)
                    Toast.makeText(this, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        } catch (e: Exception) {
            Log.e(TAG, "saveEventToFirebase exception", e)
            Toast.makeText(this, "Failed to save event: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // ------------------- Budget Dialog -------------------
    interface BudgetDialogListener { fun onBudgetCreated(budget: Budget) }
    fun showBudgetDialog(listener: BudgetDialogListener) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_budget_creator, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.show()
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        val etTitle = dialogView.findViewById<TextInputEditText>(R.id.et_expense_title)
        val etAmount = dialogView.findViewById<TextInputEditText>(R.id.et_amount)
        val etDescription = dialogView.findViewById<TextInputEditText>(R.id.et_expense_description)
        val etNotes = dialogView.findViewById<TextInputEditText>(R.id.et_notes)
        val etDate = dialogView.findViewById<TextInputEditText>(R.id.et_date)

        val spinnerCurrency = dialogView.findViewById<MaterialAutoCompleteTextView>(R.id.spinner_currency)
        val spinnerCategory = dialogView.findViewById<MaterialAutoCompleteTextView>(R.id.spinner_expense_category)
        val spinnerPayment = dialogView.findViewById<MaterialAutoCompleteTextView>(R.id.spinner_payment_method)

        spinnerCurrency?.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, listOf("ZAR","USD","EUR","GBP")))
        spinnerCategory?.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, listOf("Food","Transport","Accommodation","Other")))
        spinnerPayment?.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, listOf("Cash","Credit Card","Debit Card","Bank Transfer")))

        etDate?.setOnClickListener {
            try {
                val calendar = Calendar.getInstance()
                DatePickerDialog(this@MainActivity, { _, y, m, d ->
                    etDate.setText(String.format("%04d-%02d-%02d", y, m + 1, d))
                }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
            } catch (e: Exception) {
                Log.e(TAG, "DatePicker error", e)
            }
        }

        dialogView.findViewById<View>(R.id.btn_create)?.setOnClickListener {
            try {
                val amountText = etAmount?.text?.toString().orEmpty()
                val amount = amountText.toDoubleOrNull() ?: 0.0

                val budget = Budget(
                    id = "",
                    title = etTitle?.text.toString().ifBlank { "Untitled" },
                    amount = amount, // ✅ stays Double, Firebase will store as Double or Long
                    description = etDescription?.text.toString().ifBlank { "" },
                    notes = etNotes?.text.toString().ifBlank { "" },
                    currency = spinnerCurrency?.text.toString().ifBlank { "ZAR" },
                    category = spinnerCategory?.text.toString().ifBlank { "Other" },
                    paymentMethod = spinnerPayment?.text.toString().ifBlank { "Cash" },
                    date = etDate?.text.toString()
                )
                saveBudgetToFirebase(budget)
                listener.onBudgetCreated(budget)
                dialog.dismiss()
            } catch (e: Exception) {
                Log.e(TAG, "Error creating budget", e)
                Toast.makeText(this, "Failed to create budget: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }

        dialogView.findViewById<View>(R.id.btn_cancel)?.setOnClickListener { dialog.dismiss() }
        dialogView.findViewById<View>(R.id.btn_close)?.setOnClickListener { dialog.dismiss() }
    }

    private fun saveBudgetToFirebase(budget: Budget) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "Not signed in. Budget not saved.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val uid = currentUser.uid
            val database = FirebaseDatabase.getInstance().getReference("budgets").child(uid)
            val newBudgetRef = database.push()
            budget.id = newBudgetRef.key ?: ""
            newBudgetRef.setValue(budget)
                .addOnSuccessListener { Toast.makeText(this, "Budget saved!", Toast.LENGTH_SHORT).show() }
                .addOnFailureListener { e ->
                    Log.e(TAG, "saveBudgetToFirebase failed", e)
                    Toast.makeText(this, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        } catch (e: Exception) {
            Log.e(TAG, "saveBudgetToFirebase exception", e)
            Toast.makeText(this, "Failed to save budget: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    // ------------------- Itinerary Dialog -------------------
    interface ItineraryDialogListener { fun onItemCreated(item: ItineraryItem) }
    fun showItineraryDialog(listener: ItineraryDialogListener) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_itinerary_creator, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.show()
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        val etTitle = dialogView.findViewById<TextInputEditText>(R.id.et_title)
        val etDescription = dialogView.findViewById<TextInputEditText>(R.id.et_description)
        val etLocation = dialogView.findViewById<TextInputEditText>(R.id.et_location)
        val etDate = dialogView.findViewById<TextInputEditText>(R.id.et_date)
        val etTime = dialogView.findViewById<TextInputEditText>(R.id.et_time)
        val etDuration = dialogView.findViewById<TextInputEditText>(R.id.et_duration)

        etDate?.setOnClickListener {
            try {
                val calendar = Calendar.getInstance()
                DatePickerDialog(this@MainActivity, { _, y, m, d ->
                    etDate.setText(String.format("%04d-%02d-%02d", y, m + 1, d))
                }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
            } catch (e: Exception) {
                Log.e(TAG, "Itinerary date picker error", e)
            }
        }

        etTime?.setOnClickListener {
            try {
                val calendar = Calendar.getInstance()
                TimePickerDialog(this@MainActivity, { _, h, m ->
                    etTime.setText(String.format("%02d:%02d", h, m))
                }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show()
            } catch (e: Exception) {
                Log.e(TAG, "Itinerary time picker error", e)
            }
        }

        dialogView.findViewById<View>(R.id.btn_create)?.setOnClickListener {
            try {
                val item = ItineraryItem(
                    id = "",
                    title = etTitle?.text.toString().ifBlank { "Untitled" },
                    description = etDescription?.text.toString().ifBlank { "" },
                    location = etLocation?.text.toString().ifBlank { "" },
                    date = etDate?.text.toString().ifBlank { "" },
                    time = etTime?.text.toString().ifBlank { "" },
                    duration = etDuration?.text.toString().ifBlank { "" },
                    type = ""
                )
                saveItineraryToFirebase(item)
                listener.onItemCreated(item)
                dialog.dismiss()
            } catch (e: Exception) {
                Log.e(TAG, "Error creating itinerary item", e)
                Toast.makeText(this, "Failed to create item: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }

        dialogView.findViewById<View>(R.id.btn_cancel)?.setOnClickListener { dialog.dismiss() }
        dialogView.findViewById<View>(R.id.btn_close)?.setOnClickListener { dialog.dismiss() }
    }

    private fun saveItineraryToFirebase(item: ItineraryItem) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "Not signed in. Itinerary not saved.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val database = FirebaseDatabase.getInstance().getReference("itineraries").child(currentUser.uid)
            val newRef = database.push()
            item.id = newRef.key ?: ""
            newRef.setValue(item)
                .addOnSuccessListener { Toast.makeText(this, "Itinerary saved!", Toast.LENGTH_SHORT).show() }
                .addOnFailureListener { e ->
                    Log.e(TAG, "saveItineraryToFirebase failed", e)
                    Toast.makeText(this, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        } catch (e: Exception) {
            Log.e(TAG, "saveItineraryToFirebase exception", e)
            Toast.makeText(this, "Failed to save itinerary: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }
}
