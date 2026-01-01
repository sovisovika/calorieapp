package com.example.calorieapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSetupScreen(
    onContinueClick: (String, Int, Double, Double, String, String) -> Unit, 
    onBackClick: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var selectedGender by remember { mutableStateOf("Male") }
    var primaryGoal by remember { mutableStateOf("Maintain Weight") }
    val goalOptions = listOf("Lose Weight", "Maintain Weight", "Gain Weight")
    val foodEatingStyles = listOf("I eat whatever I want", "I try to eat healthy", "I follow a strict diet")
    var foodEatingStyle by remember { mutableStateOf(foodEatingStyles.first()) }
    var isFoodStyleExpanded by remember { mutableStateOf(false) }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
             Button(onClick = onBackClick, colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.Black)) {
                Text("←", fontSize = 24.sp)
            }
            Text("Complete Your Profile", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        
        Spacer(modifier = Modifier.height(15.dp))
        
        // Progress Bar placeholder
        LinearProgressIndicator(
            progress = { 0.5f },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            color = MaterialTheme.colorScheme.primary,
        )

        Spacer(modifier = Modifier.height(15.dp))
        Text(
            text = "\uD83E\uDEC6\u200B",
            fontSize = 60.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black.copy(alpha = 0.8f),
            modifier = Modifier.padding(top = 8.dp)

        )
        
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).weight(1f)) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Enter Your Name") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                GenderOption("Male", selectedGender == "Male") { selectedGender = "Male" }
                GenderOption("Female", selectedGender == "Female") { selectedGender = "Female" }
            }

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = age,
                onValueChange = { age = it },
                label = { Text("Age") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )

            Spacer(modifier = Modifier.height(15.dp))

            OutlinedTextField(
                value = weight,
                onValueChange = { weight = it },
                label = { Text("Weight (kg)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )

            Spacer(modifier = Modifier.height(15.dp))

            OutlinedTextField(
                value = height,
                onValueChange = { height = it },
                label = { Text("Height (cm)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            ExposedDropdownMenuBox(expanded = isFoodStyleExpanded, onExpandedChange = { isFoodStyleExpanded = it }) {
                OutlinedTextField(
                    value = foodEatingStyle,
                    onValueChange = {},
                    label = { Text("Food Eating Style") },
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isFoodStyleExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    shape = RoundedCornerShape(8.dp)
                )
                ExposedDropdownMenu(expanded = isFoodStyleExpanded, onDismissRequest = { isFoodStyleExpanded = false }) {
                    foodEatingStyles.forEach {
                        DropdownMenuItem(text = { Text(it) }, onClick = {
                            foodEatingStyle = it
                            isFoodStyleExpanded = false
                        })
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text("Primary Goal", fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Start))
            Spacer(modifier = Modifier.height(8.dp))
            goalOptions.forEach { goal ->
                GoalRadioButton(
                    text = goal,
                    selected = primaryGoal == goal,
                    onClick = { primaryGoal = goal }
                )
            }
        }

        Spacer(modifier = Modifier.height(15.dp))

        Button(
            onClick = { 
                onContinueClick(
                    name,
                    age.toIntOrNull() ?: 0,
                    weight.toDoubleOrNull() ?: 0.0,
                    height.toDoubleOrNull() ?: 0.0,
                    selectedGender,
                    primaryGoal
                )
             },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text("Continue", fontSize = 18.sp, color = Color.White)
        }
    }
}

@Composable
fun GenderOption(gender: String, isSelected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.LightGray, shape = RoundedCornerShape(30.dp)),
             contentAlignment = Alignment.Center
        ) {
             Text(gender.first().toString(), fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(gender, color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray)
    }
}

@Composable
fun GoalRadioButton(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick
        )
        Text(
            text = text,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}
