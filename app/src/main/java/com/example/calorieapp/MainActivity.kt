package com.example.calorieapp

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.room.Room
import com.example.calorieapp.data.local.AppDatabase
import com.example.calorieapp.data.local.entity.MealEntity
import com.example.calorieapp.data.local.entity.UserEntity
import com.example.calorieapp.ui.screens.*
import com.example.calorieapp.ui.theme.CalorieAppTheme
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppNavigation()
        }
    }
}

@Composable
fun AppNavigation() {
    var useDarkTheme by remember { mutableStateOf(false) }
    var allNotificationsEnabled by remember { mutableStateOf(true) }
    var mealRemindersEnabled by remember { mutableStateOf(true) }
    var hydrationRemindersEnabled by remember { mutableStateOf(true) }
    var progressReportsEnabled by remember { mutableStateOf(true) }
    var snoozeUntil by remember { mutableStateOf<Long?>(null) }
    var quietHoursEnabled by remember { mutableStateOf(false) }
    var quietHoursStart by remember { mutableStateOf(LocalTime.of(22, 0)) } // 10 PM
    var quietHoursEnd by remember { mutableStateOf(LocalTime.of(8, 0)) } // 8 AM
    var isProfilePrivate by remember { mutableStateOf(false) }
    var analyticsEnabled by remember { mutableStateOf(true) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Initialize Database
    val db = remember {
        Room.databaseBuilder(
            context,
            AppDatabase::class.java, "calorie-app-db"
        )
        .fallbackToDestructiveMigration() // Handle migration (version 1 -> 2) destructively for simplicity
        .build()
    }
    
    val mealsState by db.mealDao().getAllMeals().collectAsState(initial = emptyList())
    val addedMealItems = mealsState.map { 
        MealItemData(it.name, it.calories, it.protein, it.carbs, it.fat, Color(it.color), it.imageUrl) 
    }

    // Calculate totals from DB data
    val currentCalories = addedMealItems.sumOf { it.calories }
    val currentProtein = addedMealItems.sumOf { it.protein }
    val currentCarbs = addedMealItems.sumOf { it.carbs }
    val currentFat = addedMealItems.sumOf { it.fat }

    CalorieAppTheme(darkTheme = useDarkTheme) {
        val navController = rememberNavController()
        // Simple state to show splash first
        var showSplash by remember { mutableStateOf(true) }

        // In a real app, this should be in a ViewModel
        var userEmail by remember { mutableStateOf("") }

        // State to persist the user name across navigation
        var userName by remember { mutableStateOf("User") }
        var userAge by remember { mutableIntStateOf(0) }
        var userWeight by remember { mutableDoubleStateOf(0.0) }
        var userHeight by remember { mutableDoubleStateOf(0.0) }
        var userGender by remember { mutableStateOf("Male") } // Default value
        var userGoal by remember { mutableStateOf("Maintain Weight") } // Default value

        var calorieGoal by remember { mutableIntStateOf(2000) }

        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route

        if (showSplash) {
            SplashScreen {
                showSplash = false
            }
        } else {
            Scaffold(
                bottomBar = {
                    // Only show bottom bar on main screens
                    if (currentRoute?.startsWith("home") == true || currentRoute == "add_meal" || currentRoute == "reports" || currentRoute?.startsWith("settings") == true || currentRoute == "edit_profile" || currentRoute == "notifications" || currentRoute == "privacy" || currentRoute == "help") {
                        BottomNavigationBar(
                            currentRoute = currentRoute,
                            onHomeClick = { 
                                navController.navigate("home/$userName") { 
                                    popUpTo("home/{name}") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onAddMealClick = { navController.navigate("add_meal") },
                            onReportsClick = { navController.navigate("reports") },
                            onSettingsClick = { 
                                navController.navigate("settings/$userName")
                            }
                        )
                    }
                },
                floatingActionButton = {
                    if (currentRoute?.startsWith("home") == true) {
                        FloatingActionButton(onClick = { navController.navigate("add_meal") }) {
                            Icon(Icons.Filled.Add, contentDescription = "Add Meal")
                        }
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    NavHost(navController = navController, startDestination = "onboarding") {
                        composable("onboarding") {
                            OnboardingScreen(onNextClick = { navController.navigate("login") })
                        }
                        composable("login") {
                            LoginScreen(
                                onLoginClick = { email, password ->
                                    scope.launch {
                                        val user = db.userDao().getUserByEmail(email)
                                        if (user != null && user.password == password) {
                                            userEmail = email
                                            userName = "${user.firstName} ${user.lastName}"
                                            // Populate other user details
                                            userAge = user.age
                                            userWeight = user.weight
                                            userHeight = user.height
                                            userGender = user.gender
                                            userGoal = user.goal
                                            
                                            // Recalculate calorie goal based on loaded data
                                            val bmr = if (user.gender == "Male") {
                                                88.362 + (13.397 * user.weight) + (4.799 * user.height) - (5.677 * user.age)
                                            } else {
                                                447.593 + (9.247 * user.weight) + (3.098 * user.height) - (4.330 * user.age)
                                            }
                                            calorieGoal = when (user.goal) {
                                                "Lose Weight" -> (bmr * 0.8).toInt()
                                                "Gain Weight" -> (bmr * 1.2).toInt()
                                                else -> bmr.toInt() // Maintain Weight
                                            }

                                            // Check if profile is setup (age > 0 as proxy)
                                            if (user.age == 0) {
                                                navController.navigate("profile_setup") {
                                                    popUpTo("onboarding") { inclusive = true }
                                                }
                                            } else {
                                                navController.navigate("home/${user.firstName} ${user.lastName}") {
                                                    popUpTo("onboarding") { inclusive = true }
                                                }
                                            }
                                        } else {
                                            Toast.makeText(context, "Invalid credentials", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                onSignUpClick = { navController.navigate("signup") },
                                onBackClick = { navController.popBackStack() },
                                onForgotPasswordClick = { navController.navigate("reset_password") }
                            )
                        }
                        composable("reset_password") {
                            ResetPasswordScreen(
                                onBackClick = { navController.popBackStack() },
                                onSendLinkClick = { _ ->
                                    // TODO: Handle password reset logic
                                    navController.popBackStack()
                                }
                            )
                        }
                        composable("signup") {
                            SignUpScreen(
                                onSignUpClick = { firstName, lastName, email, password ->
                                    scope.launch {
                                        val existingUser = db.userDao().getUserByEmail(email)
                                        if (existingUser != null) {
                                            Toast.makeText(context, "User already exists", Toast.LENGTH_SHORT).show()
                                        } else {
                                            db.userDao().insertUser(
                                                UserEntity(
                                                    firstName = firstName,
                                                    lastName = lastName,
                                                    email = email,
                                                    password = password
                                                )
                                            )
                                            userName = "$firstName $lastName"
                                            userEmail = email
                                            navController.navigate("signup_success")
                                        }
                                    }
                                },
                                onBackClick = { navController.popBackStack() },
                                onLoginClick = { navController.navigate("login") }
                            )
                        }
                        composable("signup_success") {
                            SignUpSuccessScreen(
                                onContinueClick = { 
                                    navController.navigate("login") {
                                        popUpTo("signup_success") { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable("profile_setup") {
                            ProfileSetupScreen(
                                onContinueClick = { name, age, weight, height, gender, goal ->
                                    val finalName = if (name.isBlank()) userName else name // Use signed up name if field is empty
                                    userName = finalName
                                    userAge = age
                                    userWeight = weight.toDouble()
                                    userHeight = height.toDouble()
                                    userGender = gender
                                    userGoal = goal
                                    // BMR Calculation (Harris-Benedict Equation)
                                    val bmr = if (gender == "Male") {
                                        88.362 + (13.397 * weight) + (4.799 * height) - (5.677 * age)
                                    } else {
                                        447.593 + (9.247 * weight) + (3.098 * height) - (4.330 * age)
                                    }
                                    calorieGoal = when (goal) {
                                        "Lose Weight" -> (bmr * 0.8).toInt()
                                        "Gain Weight" -> (bmr * 1.2).toInt()
                                        else -> bmr.toInt() // Maintain Weight
                                    }

                                    // Update User in DB
                                    scope.launch {
                                        val currentUser = db.userDao().getUserByEmail(userEmail)
                                        if (currentUser != null) {
                                            val updatedUser = currentUser.copy(
                                                age = age,
                                                weight = weight,
                                                height = height,
                                                gender = gender,
                                                goal = goal
                                            )
                                            db.userDao().updateUser(updatedUser)
                                        }
                                    }

                                    navController.navigate("home/$finalName") {
                                        popUpTo("onboarding") { inclusive = true }
                                    }
                                },
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                        composable(
                            "home/{name}",
                            arguments = listOf(navArgument("name") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val name = backStackEntry.arguments?.getString("name") ?: "User"
                            // Update persistent user name
                            LaunchedEffect(name) {
                                if (name != "{name}") userName = name
                            }
                            
                            HomeScreen(
                                name = name,
                                onBackClick = { navController.popBackStack() },
                                onMealClick = { mealName ->
                                    navController.navigate("detail/$mealName")
                                },
                                totalCalories = currentCalories,
                                totalProtein = currentProtein,
                                totalCarbs = currentCarbs,
                                totalFat = currentFat,
                                addedMeals = addedMealItems,
                                calorieGoal = calorieGoal
                            )
                        }
                        composable("add_meal") {
                            AddMealScreen(
                                onBackClick = { navController.popBackStack() },
                                onAddMeal = { _, _, _, _, items ->
                                    scope.launch {
                                        items.forEach { item ->
                                            db.mealDao().insertMeal(
                                                MealEntity(
                                                    name = item.name,
                                                    calories = item.calories,
                                                    protein = item.protein,
                                                    carbs = item.carbs,
                                                    fat = item.fat,
                                                    color = item.color.toArgb(),
                                                    imageUrl = item.imageUrl
                                                )
                                            )
                                        }
                                    }
                                    navController.navigate("reports") {
                                        popUpTo("add_meal") { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable("reports") {
                            ReportsScreen(
                                onBackClick = { navController.popBackStack() },
                                onDeleteMeal = { meal ->
                                    // Finding entity by properties (imperfect but works for simple case)
                                    // ideally we pass ID, but MealItemData doesn't have ID.
                                    // For now, we iterate and find matching meal in mealsState
                                    val entityToDelete = mealsState.find { 
                                        it.name == meal.name && it.calories == meal.calories 
                                    }
                                    if (entityToDelete != null) {
                                        scope.launch {
                                            db.mealDao().deleteMeal(entityToDelete)
                                        }
                                    }
                                },
                                currentCalories = currentCalories,
                                currentProtein = currentProtein,
                                currentCarbs = currentCarbs,
                                currentFat = currentFat,
                                addedMeals = addedMealItems
                            )
                        }
                        composable(
                            "settings/{name}",
                            arguments = listOf(navArgument("name") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val name = backStackEntry.arguments?.getString("name") ?: "User"
                            SettingsScreen(
                                name = name,
                                email = userEmail,
                                useDarkTheme = useDarkTheme,
                                onThemeChange = { useDarkTheme = it },
                                onBackClick = { navController.popBackStack() },
                                onLogoutClick = {
                                    navController.navigate("login") {
                                        popUpTo("home/{name}") { inclusive = true }
                                    }
                                },
                                onEditProfileClick = { navController.navigate("edit_profile") },
                                onNotificationsClick = { navController.navigate("notifications") },
                                onPrivacyClick = { navController.navigate("privacy") },
                                onHelpClick = { navController.navigate("help") }
                            )
                        }
                        composable("edit_profile") {
                            EditProfileScreen(
                                name = userName,
                                email = userEmail,
                                age = userAge,
                                weight = userWeight,
                                height = userHeight,
                                goal = userGoal,
                                onBackClick = { navController.popBackStack() },
                                onSaveClick = { newName, newAge, newWeight, newHeight, newGoal ->
                                    userName = newName
                                    userAge = newAge
                                    userWeight = newWeight
                                    userHeight = newHeight
                                    userGoal = newGoal
                                    // Recalculate BMR and calorie goal
                                    val bmr = if (userGender == "Male") {
                                        88.362 + (13.397 * newWeight) + (4.799 * newHeight) - (5.677 * newAge)
                                    } else {
                                        447.593 + (9.247 * newWeight) + (3.098 * newHeight) - (4.330 * newAge)
                                    }
                                    calorieGoal = when (newGoal) {
                                        "Lose Weight" -> (bmr * 0.8).toInt()
                                        "Gain Weight" -> (bmr * 1.2).toInt()
                                        else -> bmr.toInt() // Maintain Weight
                                    }

                                    // Update User in DB
                                    scope.launch {
                                        val currentUser = db.userDao().getUserByEmail(userEmail)
                                        if (currentUser != null) {
                                            val updatedUser = currentUser.copy(
                                                firstName = newName.split(" ").firstOrNull() ?: newName,
                                                lastName = newName.split(" ").drop(1).joinToString(" "),
                                                age = newAge,
                                                weight = newWeight,
                                                height = newHeight,
                                                goal = newGoal
                                            )
                                            db.userDao().updateUser(updatedUser)
                                        }
                                    }

                                    navController.popBackStack()
                                }
                            )
                        }
                        composable("notifications") {
                            val snoozeStatus = snoozeUntil?.let {
                                val formatter = DateTimeFormatter.ofPattern("h:mm a").withZone(ZoneId.systemDefault())
                                "Until ${formatter.format(Instant.ofEpochMilli(it))}"
                            } ?: "Off"

                            val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")

                            NotificationsScreen(
                                onBackClick = { navController.popBackStack() },
                                allNotificationsEnabled = allNotificationsEnabled,
                                onAllNotificationsChange = { allNotificationsEnabled = it },
                                mealRemindersEnabled = mealRemindersEnabled,
                                onMealRemindersChange = { mealRemindersEnabled = it },
                                hydrationRemindersEnabled = hydrationRemindersEnabled,
                                onHydrationRemindersChange = { hydrationRemindersEnabled = it },
                                progressReportsEnabled = progressReportsEnabled,
                                onProgressReportsChange = { progressReportsEnabled = it },
                                snoozeStatus = snoozeStatus,
                                onSnoozeSelected = { minutes ->
                                    snoozeUntil = if (minutes > 0) {
                                        System.currentTimeMillis() + minutes * 60 * 1000
                                    } else {
                                        null
                                    }
                                },
                                quietHoursEnabled = quietHoursEnabled,
                                onQuietHoursChange = { quietHoursEnabled = it },
                                quietHoursStart = quietHoursStart.format(timeFormatter),
                                quietHoursEnd = quietHoursEnd.format(timeFormatter),
                                onStartTimeClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute -> quietHoursStart = LocalTime.of(hour, minute) },
                                        quietHoursStart.hour,
                                        quietHoursStart.minute,
                                        false
                                    ).show()
                                },
                                onEndTimeClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute -> quietHoursEnd = LocalTime.of(hour, minute) },
                                        quietHoursEnd.hour,
                                        quietHoursEnd.minute,
                                        false
                                    ).show()
                                }
                            )
                        }
                        composable("privacy") {
                            PrivacyScreen(
                                onBackClick = { navController.popBackStack() },
                                onDeleteAccount = {
                                    // TODO: Implement account deletion logic
                                    navController.navigate("login") {
                                        popUpTo("onboarding") { inclusive = true }
                                    }
                                },
                                isProfilePrivate = isProfilePrivate,
                                onProfileVisibilityChange = { isProfilePrivate = it },
                                analyticsEnabled = analyticsEnabled,
                                onAnalyticsChange = { analyticsEnabled = it },
                                onPrivacyPolicyClick = { navController.navigate("detail/Privacy Policy") },
                                onTermsOfServiceClick = { navController.navigate("detail/Terms of Service") }
                            )
                        }
                        composable("help") {
                            HelpAndSupportScreen(
                                onBackClick = { navController.popBackStack() },
                                onContactClick = {
                                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:support@calorieapp.com")
                                        putExtra(Intent.EXTRA_SUBJECT, "Calorie App Support Request")
                                    }
                                    context.startActivity(intent)
                                }
                            )
                        }
                        composable(
                            "detail/{title}",
                            arguments = listOf(navArgument("title") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val title = backStackEntry.arguments?.getString("title") ?: "Details"
                            DetailScreen(
                                title = title,
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BottomNavigationBar(
    currentRoute: String?,
    onHomeClick: () -> Unit,
    onAddMealClick: () -> Unit,
    onReportsClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    NavigationBar {
        NavigationBarItem(
            icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
            label = { Text("Home") },
            selected = currentRoute?.startsWith("home") == true,
            onClick = onHomeClick
        )
        NavigationBarItem(
            icon = { Icon(Icons.Filled.Add, contentDescription = "Add Meal") },
            label = { Text("Add") },
            selected = currentRoute == "add_meal",
            onClick = onAddMealClick
        )
        NavigationBarItem(
            icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Reports") },
            label = { Text("Reports") },
            selected = currentRoute == "reports",
            onClick = onReportsClick
        )
        NavigationBarItem(
            icon = { Icon(Icons.Filled.Settings, contentDescription = "Settings") },
            label = { Text("Settings") },
            selected = currentRoute?.startsWith("settings") == true,
            onClick = onSettingsClick
        )
    }
}
