package com.example.practical_7

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.practical_7.db.DatabaseHelper
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private val personList = ArrayList<Person>()
    private lateinit var personAdapter: PersonAdapter
    private lateinit var db: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        db = DatabaseHelper(this)

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView1)
        personAdapter = PersonAdapter(this, personList)

        recyclerView.adapter = personAdapter
        recyclerView.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this)

        findViewById<FloatingActionButton>(R.id.fab).setOnClickListener {
            networkDb()
        }
    }

    fun deletePerson(position: Int) {
        val deleted = personList[position]
        db.deletePerson(deleted)
        personList.removeAt(position)
        personAdapter.notifyItemRemoved(position)
        Toast.makeText(this, "${deleted.name} deleted", Toast.LENGTH_LONG).show()
    }

    private fun networkDb() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val data = HttpRequest().makeServiceCall(
                    "https://api.json-generator.com/templates/z261_sbMhYtq/data",
                    "1rur8n51jpp75r49a1wq6hvzwrz9j34mz5u8ir1h"
                )

                withContext(Dispatchers.Main) {
                    if (data != null) {
                        getPersonDetailsFromJson(data)
                    }
                }

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun getPersonDetailsFromJson(data: String) {
        val oldSize = personList.size
        personList.clear()
        personAdapter.notifyItemRangeRemoved(0, oldSize)

        try {
            val jsonArray = JSONArray(data)
            for (i in 0 until jsonArray.length()) {

                val jsonObject = jsonArray[i] as JSONObject
                val person = Person(jsonObject)

                personList.add(person)

                try {
                    if (db.getPerson(person.id) == null)
                        db.insertPerson(person)
                    else
                        db.updatePerson(person)

                } catch (e: Exception) {
                    e.printStackTrace()
                }

            }
            personAdapter.notifyItemRangeInserted(0, personList.size)

        } catch (e: JSONException) {
            e.printStackTrace()
        }

        Toast.makeText(this, "Data fetched from network", Toast.LENGTH_LONG).show()
    }


    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {

            R.id.action_db -> {
                loadFromDatabase()
                true
            }

            R.id.action_newdb -> {
                networkDb()
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun loadFromDatabase() {
        val list = db.allPersons

        val jsonArray = JSONArray()
        for (p in list) {
            val obj = JSONObject()
            obj.put("id", p.id)
            obj.put("name", p.name)
            obj.put("age", p.age)
            jsonArray.put(obj)
        }

        getPersonDetailsFromJson(jsonArray.toString())
    }
}
