package com.godrej.devapp

import android.os.Bundle
import android.widget.*
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.android.FlutterView
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {
    private lateinit var methodChannel: MethodChannel
    private var isFlutterReady = false
    private lateinit var videoContainer: FrameLayout
    private var flutterView: FlutterView? = null

    // UI components
    private lateinit var statusText: TextView
    private lateinit var userNameInput: EditText
    private lateinit var usersSpinner: Spinner
    private lateinit var deleteButton: Button
    private lateinit var verifyButton: Button
    private lateinit var survStateButton : Button // This was in your original code

    // State variables
    private var currentUserName: String? = null
    private var isStreamStarted = false
    private var usersList: List<Map<String, Any>> = emptyList()
    private var selectedUserForDeletion: Map<String, Any>? = null
    private var isVerifyModeActive = false
    private var isSurvStateActive = false // This was in your original code

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        methodChannel = MethodChannel(flutterEngine.dartExecutor.binaryMessenger, "advantis_vdp_sdk")
        isFlutterReady = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupUI()
        setupFlutterView()
    }

    private fun setupFlutterView() {
        flutterView = FlutterView(this)
        videoContainer.addView(
            flutterView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        flutterView?.visibility = android.view.View.GONE
        flutterEngine?.let { engine ->
            flutterView?.attachToFlutterEngine(engine)
        }
    }

    private fun setupUI() {
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 20)
        }

        // Status text
        statusText = TextView(this).apply {
            text = "Ready"
            textSize = 16f
            setPadding(16, 16, 16, 16)
            setBackgroundColor(android.graphics.Color.parseColor("#f5f5f5"))
        }

        // User input section
        val inputSection = createInputSection()

        // Video container
        videoContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                400
            )
            setBackgroundColor(android.graphics.Color.BLACK)
        }

        // Users dropdown section
        val dropdownSection = createDropdownSection()

        // Action buttons
        val actionsSection = createActionsSection()

        mainLayout.addView(statusText)
        mainLayout.addView(inputSection)
        mainLayout.addView(videoContainer)
        mainLayout.addView(dropdownSection)
        mainLayout.addView(actionsSection)

        setContentView(mainLayout)
    }

    private fun createInputSection(): LinearLayout {
        val section = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 20)
        }

        userNameInput = EditText(this).apply {
            hint = "Enter User Name"
            setPadding(16, 16, 16, 16)
        }

        section.addView(userNameInput)
        return section
    }

    private fun createDropdownSection(): LinearLayout {
        val section = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 20, 0, 20)
            setBackgroundColor(android.graphics.Color.parseColor("#fff3e0"))
        }

        val title = TextView(this).apply {
            text = "User Management"
            textSize = 16f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 10)
        }

        usersSpinner = Spinner(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                    if (position > 0 && usersList.isNotEmpty()) {
                        selectedUserForDeletion = usersList[position - 1]
                        val userName = selectedUserForDeletion!!["name"] as String
                        updateStatus("Selected: $userName")
                        deleteButton.isEnabled = true

                        val args = mapOf(
                            "userId" to selectedUserForDeletion!!["id"],
                            "userName" to userName
                        )
                        callSDKMethodWithArgs("selectUserForDeletion", args) { }
                    } else {
                        selectedUserForDeletion = null
                        deleteButton.isEnabled = false
                        updateStatus("No user selected")
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {
                    selectedUserForDeletion = null
                    deleteButton.isEnabled = false
                }
            }
        }

        val buttonLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        deleteButton = Button(this).apply {
            text = "Delete User"
            setOnClickListener { deleteUser() }
            isEnabled = false
            setBackgroundColor(android.graphics.Color.parseColor("#d32f2f"))
            setTextColor(android.graphics.Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply { setMargins(0, 0, 5, 0) }
        }

        verifyButton = Button(this).apply {
            text = if (isVerifyModeActive) "Verify User" else "Start Verify"
            setOnClickListener { toggleVerifyMode() }
            setBackgroundColor(android.graphics.Color.parseColor("#4caf50"))
            setTextColor(android.graphics.Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply { setMargins(5, 0, 0, 0) }
        }

        buttonLayout.addView(deleteButton)
        buttonLayout.addView(verifyButton)

        section.addView(title)
        section.addView(usersSpinner)
        section.addView(buttonLayout)
        return section
    }

    private fun createActionsSection(): ScrollView {
        val scrollView = ScrollView(this)
        val buttonLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val buttons = listOf(
            "Start Stream" to { startStream() },
            "Add User" to { addUser() },
            "Load Users" to { loadUsers() },
            "Connect" to { callMethod("connectOnPageInit") },
            "Disconnect" to { disconnect() },
            "Show Video" to { showVideoFeed() },
            "Hide Video" to { hideVideoFeed() }
        )

        buttons.forEach { (text, action) ->
            buttonLayout.addView(createButton(text, action))
        }

        // NEW BUTTONS ADDED HERE
        buttonLayout.addView(createButton("Get Surveillance State", ::getSurveillanceState))
        buttonLayout.addView(createButton("Toggle Surveillance State", ::toggleSurveillanceState))
        // END OF NEW BUTTONS

        scrollView.addView(buttonLayout)
        return scrollView
    }

    private fun createButton(text: String, action: () -> Unit): Button {
        return Button(this).apply {
            this.text = text
            setOnClickListener {
                if (isFlutterReady) action()
                else updateStatus("Flutter not ready")
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 5, 0, 5)
            }
        }
    }

    // Core functionality
    private fun startStream() {
        val userName = userNameInput.text.toString().trim()
        if (userName.isEmpty()) {
            updateStatus("Enter user name first")
            return
        }

        updateStatus("Starting stream for $userName...")

        callSDKMethod("connectOnPageInit") { connectResult ->
            if (connectResult == true) {
                callSDKMethodWithArgs("setUserName", userName) { _ ->
                    callSDKMethodWithArgs("confirmUserStream", userName) { _ ->
                        currentUserName = userName
                        isStreamStarted = true
                        showVideoFeed()
                        updateStatus("Stream active for $userName")
                    }
                }
            } else {
                updateStatus("Connection failed")
            }
        }
    }

    private fun addUser() {
        if (currentUserName == null) {
            updateStatus("Start stream first")
            return
        }

        updateStatus("Adding user: $currentUserName...")

        callSDKMethodWithArgs("addUser", currentUserName) { result ->
            val resultString = result.toString()
            updateStatus(resultString)
            if (resultString.contains("Success")) {
                resetUI()
                loadUsers() // Refresh users list
            }
        }
    }

    private fun loadUsers() {
        updateStatus("Loading users...")

        callSDKMethod("loadUsers") { result ->
            runOnUiThread {
                if (result is Map<*, *>) {
                    try {
                        val success = result["success"] as? Boolean ?: false
                        val users = result["users"] as? List<Map<String, Any>> ?: emptyList()
                        val count = result["count"] as? Int ?: 0

                        if (success && users.isNotEmpty()) {
                            usersList = users
                            populateUsersDropdown(users)
                            updateStatus("Loaded $count users")
                        } else {
                            updateStatus("No users found")
                            populateUsersDropdown(emptyList())
                        }
                    } catch (e: Exception) {
                        updateStatus("Error parsing users: ${e.message}")
                        populateUsersDropdown(emptyList())
                    }
                } else {
                    updateStatus("Invalid response format")
                    populateUsersDropdown(emptyList())
                }
            }
        }
    }

    private fun populateUsersDropdown(users: List<Map<String, Any>>) {
        val userNames = mutableListOf<String>()
        userNames.add("Select user...")

        users.forEach { user ->
            val name = user["name"] as? String ?: "Unknown"
            val id = user["id"] as? String ?: ""
            userNames.add("$name (ID: $id)")
        }

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, userNames)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        usersSpinner.adapter = adapter
    }

    private fun deleteUser() {
        if (selectedUserForDeletion == null) {
            updateStatus("Select a user first")
            return
        }

        val userName = selectedUserForDeletion!!["name"] as String
        updateStatus("Deleting $userName...")
        deleteButton.isEnabled = false

        callSDKMethod("deleteSelectedUser") { result ->
            runOnUiThread {
                deleteButton.isEnabled = true
                if (result is Map<*, *>) {
                    val success = result["success"] as? Boolean ?: false
                    val message = result["message"] as? String ?: "Unknown result"
                    updateStatus(message)

                    if (success) {
                        loadUsers() // Refresh users list
                    }
                } else {
                    updateStatus("Delete operation failed")
                }
            }
        }
    }

    // NEW: Verify user functionality
    private fun toggleVerifyMode() {
        if (!isVerifyModeActive) {
            startVerifyMode()
        } else {
            performVerifyUser()
        }
    }

    private fun startVerifyMode() {
        updateStatus("Starting verify mode...")
        verifyButton.isEnabled = false

        callSDKMethod("startVerifyMode") { result ->
            runOnUiThread {
                verifyButton.isEnabled = true
                if (result == true) {
                    isVerifyModeActive = true
                    verifyButton.text = "Verify User"
                    verifyButton.setBackgroundColor(android.graphics.Color.parseColor("#ff9800"))
                    showVideoFeed()
                    updateStatus("Verify mode active - Video ready for verification")
                } else {
                    updateStatus("Failed to start verify mode")
                }
            }
        }
    }

    private fun performVerifyUser() {
        updateStatus("Verifying user...")
        verifyButton.isEnabled = false

        callSDKMethod("verifyUser") { result ->
            runOnUiThread {
                verifyButton.isEnabled = true
                val resultString = result.toString()
                updateStatus(resultString)

                if (resultString.contains("Success")) {
                    // Reset verify mode after successful verification
                    resetVerifyMode()
                    updateStatus("User verified successfully")
                }
            }
        }
    }

    // NEW SURVEILLANCE FUNCTIONS
    private fun getSurveillanceState() {
        updateStatus("Getting surveillance state...")
        callSDKMethod("getSurvaillanceState") { result ->
            val isActive = result as? Boolean ?: false
            val state = if (isActive) "ON" else "OFF"
            updateStatus("Surveillance state: $state")
        }
    }

    private fun toggleSurveillanceState() {
        updateStatus("Toggling surveillance state...")
        callSDKMethod("toggleSurvillanceState") { result ->
            val success = result as? Boolean ?: false
            if (success) {
                updateStatus("Toggle successful. Fetching new state...")
                getSurveillanceState() // Call get state to confirm
            } else {
                updateStatus("Toggle failed")
            }
        }
    }
    // END OF NEW SURVEILLANCE FUNCTIONS

    private fun resetVerifyMode() {
        isVerifyModeActive = false
        verifyButton.text = "Start Verify"
        verifyButton.setBackgroundColor(android.graphics.Color.parseColor("#4caf50"))
        hideVideoFeed()

        // Stop verify mode in SDK
        callSDKMethod("stopVerifyMode") { }
    }

    private fun resetUI() {
        currentUserName = null
        isStreamStarted = false
        userNameInput.text.clear()
        selectedUserForDeletion = null
        populateUsersDropdown(emptyList())
        resetVerifyMode()
        hideVideoFeed()
    }

    private fun disconnect() {
        callMethod("disconnect")
        resetUI()
        updateStatus("Disconnected")
    }

    private fun showVideoFeed() {
        runOnUiThread {
            flutterView?.visibility = android.view.View.VISIBLE
            callMethod("showVideoFeed")
        }
    }

    private fun hideVideoFeed() {
        runOnUiThread {
            flutterView?.visibility = android.view.View.GONE
            callMethod("hideVideoFeed")
        }
    }

    private fun updateStatus(message: String) {
        runOnUiThread {
            statusText.text = message
        }
    }



    // Helper methods
    private fun callSDKMethod(methodName: String, callback: (Any?) -> Unit) {
        methodChannel.invokeMethod(methodName, null, object : MethodChannel.Result {
            override fun success(result: Any?) = callback(result)
            override fun error(errorCode: String, errorMessage: String?, errorDetails: Any?) {
                updateStatus("Error: $errorMessage")
            }
            override fun notImplemented() {
                updateStatus("$methodName not implemented")
            }
        })
    }

    private fun callSDKMethodWithArgs(methodName: String, args: Any?, callback: (Any?) -> Unit) {
        methodChannel.invokeMethod(methodName, args, object : MethodChannel.Result {
            override fun success(result: Any?) = callback(result)
            override fun error(errorCode: String, errorMessage: String?, errorDetails: Any?) {
                updateStatus("Error: $errorMessage")
            }
            override fun notImplemented() {
                updateStatus("$methodName not implemented")
            }
        })
    }

    private fun callMethod(methodName: String) {
        methodChannel.invokeMethod(methodName, null, object : MethodChannel.Result {
            override fun success(result: Any?) {
                updateStatus("$methodName: $result")
            }
            override fun error(errorCode: String, errorMessage: String?, errorDetails: Any?) {
                updateStatus("Error: $errorMessage")
            }
            override fun notImplemented() {
                updateStatus("$methodName not implemented")
            }
        })
    }

    override fun onDestroy() {
        super.onDestroy()
        flutterView?.detachFromFlutterEngine()
    }
}