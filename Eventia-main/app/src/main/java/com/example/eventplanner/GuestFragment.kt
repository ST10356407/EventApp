package com.example.eventplanner.ui

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.eventplanner.MainActivity
import com.example.eventplanner.R
import com.example.eventplanner.adapters.GuestAdapter
import com.example.eventplanner.models.Guest
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class GuestFragment : Fragment() {

    private lateinit var database: FirebaseDatabase
    private lateinit var guestsRef: DatabaseReference
    private lateinit var tvConfirmed: TextView
    private lateinit var tvPending: TextView
    private lateinit var tvDeclined: TextView
    private lateinit var rvGuests: RecyclerView
    private lateinit var adapter: GuestAdapter
    private val guestList = mutableListOf<Guest>()
    private lateinit var btnInvite: MaterialButton
    private val auth = FirebaseAuth.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_guest, container, false)

        // Initialize Realtime Database
        database = FirebaseDatabase.getInstance()
        val currentUser = auth.currentUser
        if (currentUser != null) {
            guestsRef = database.getReference("guests").child(currentUser.uid) // store per user
        } else {
            Toast.makeText(requireContext(), "User not logged in!", Toast.LENGTH_SHORT).show()
            return view
        }

        // Initialize TextViews for counts
        tvConfirmed = view.findViewById(R.id.tv_confirmed_count)
        tvPending = view.findViewById(R.id.tv_pending_count)
        tvDeclined = view.findViewById(R.id.tv_declined_count)

        // RecyclerView setup
        rvGuests = view.findViewById(R.id.rv_guests)
        rvGuests.layoutManager = LinearLayoutManager(context)
        rvGuests.setHasFixedSize(true)
        adapter = GuestAdapter(guestList)
        rvGuests.adapter = adapter

        // Invite button opens guest dialog
        btnInvite = view.findViewById(R.id.btn_invite_guest)
        btnInvite.setOnClickListener {
            (activity as? MainActivity)?.showGuestDialog(object : MainActivity.GuestDialogListener {
                override fun onGuestCreated(guest: Guest) {
                    saveGuestToFirebase(guest)
                }
            })
        }

        // Load guests in real-time
        loadGuestsRealtime()

        return view
    }

    // Save guest to Realtime Database per user
    private fun saveGuestToFirebase(guest: Guest) {
        val newGuestRef = guestsRef.push() // generates unique ID under user's node
        guest.id = newGuestRef.key ?: ""
        newGuestRef.setValue(guest)
            .addOnSuccessListener {
                Toast.makeText(requireContext(), "Guest saved!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(requireContext(), "Failed to save guest: ${e.message}", Toast.LENGTH_SHORT).show()
                Log.e("GuestFragment", "Failed to save guest", e)
            }
    }

    // Load guests in real-time per user
    private fun loadGuestsRealtime() {
        guestsRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                guestList.clear()
                var confirmed = 0
                var pending = 0
                var declined = 0

                snapshot.children.forEach { data ->
                    val guest = data.getValue(Guest::class.java)
                    guest?.let {
                        guestList.add(it)
                        when (it.status.lowercase()) {
                            "confirmed" -> confirmed++
                            "pending" -> pending++
                            "declined" -> declined++
                        }
                    }
                }

                tvConfirmed.text = confirmed.toString()
                tvPending.text = pending.toString()
                tvDeclined.text = declined.toString()
                adapter.notifyDataSetChanged()
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("GuestFragment", "Failed to load guests: ${error.message}", error.toException())
            }
        })
    }
}
