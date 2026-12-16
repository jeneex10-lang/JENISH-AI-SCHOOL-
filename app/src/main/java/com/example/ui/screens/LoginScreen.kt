package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SchoolConstants
import com.example.data.UserRole
import com.example.ui.components.CreditBadge
import com.example.ui.components.SchoolFooterBar
import com.example.ui.theme.StatusColors

@Composable
fun LoginScreen(
  loginError: String?,
  onClearError: () -> Unit,
  onLogin: (username: String, password: String, role: UserRole, selectedClass: Int) -> Unit,
) {
  var selectedRole by rememberSaveable { mutableStateOf(UserRole.STUDENT) }
  var username by rememberSaveable { mutableStateOf("") }
  var password by rememberSaveable { mutableStateOf("") }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }
  var selectedClass by rememberSaveable { mutableIntStateOf(4) }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    bottomBar = { SchoolFooterBar(modifier = Modifier.navigationBarsPadding()) },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(innerPadding).statusBarsPadding()
    ) {
      val isWide = maxWidth >= 840.dp
      if (isWide) {
        Row(
          modifier = Modifier.fillMaxSize().padding(24.dp),
          horizontalArrangement = Arrangement.spacedBy(24.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          LoginHeroHeader(
            modifier = Modifier.weight(1f).height(460.dp),
          )
          Box(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center,
          ) {
            LoginFormCard(
              selectedRole = selectedRole,
              onRoleChange = {
                selectedRole = it
                onClearError()
              },
              username = username,
              onUsernameChange = {
                username = it
                onClearError()
              },
              password = password,
              onPasswordChange = {
                password = it
                onClearError()
              },
              passwordVisible = passwordVisible,
              onTogglePassword = { passwordVisible = !passwordVisible },
              selectedClass = selectedClass,
              onClassChange = { selectedClass = it },
              loginError = loginError,
              onSubmit = { onLogin(username, password, selectedRole, selectedClass) },
              modifier = Modifier.widthIn(max = 520.dp),
            )
          }
        }
      } else {
        Column(
          modifier =
            Modifier.fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          LoginHeroHeader(
            modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp).height(200.dp),
          )
          LoginFormCard(
            selectedRole = selectedRole,
            onRoleChange = {
              selectedRole = it
              onClearError()
            },
            username = username,
            onUsernameChange = {
              username = it
              onClearError()
            },
            password = password,
            onPasswordChange = {
              password = it
              onClearError()
            },
            passwordVisible = passwordVisible,
            onTogglePassword = { passwordVisible = !passwordVisible },
            selectedClass = selectedClass,
            onClassChange = { selectedClass = it },
            loginError = loginError,
            onSubmit = { onLogin(username, password, selectedRole, selectedClass) },
            modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
          )
          Spacer(modifier = Modifier.height(8.dp))
        }
      }
    }
  }
}

@Composable
private fun LoginHeroHeader(modifier: Modifier = Modifier) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(24.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Image(
        painter = painterResource(id = R.drawable.img_school_banner),
        contentDescription = "BARAVALA BAVAL PRI SCHOOL Campus",
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
      )
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
                  )
              )
            )
      )
      Column(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
          ) {
            Text(
              text = "BALVATIKA & CLASSES 1 TO 8",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
          CreditBadge()
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.ic_school_emblem),
            contentDescription = SchoolConstants.APP_TITLE,
            modifier =
              Modifier.size(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primary),
            contentScale = ContentScale.Crop,
          )
          Column {
            Text(
              text = SchoolConstants.APP_TITLE,
              style = MaterialTheme.typography.headlineMedium,
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = SchoolConstants.SCHOOL_NAME,
              style = MaterialTheme.typography.titleSmall,
              color = Color.White.copy(alpha = 0.92f),
              fontWeight = FontWeight.Medium,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun LoginFormCard(
  selectedRole: UserRole,
  onRoleChange: (UserRole) -> Unit,
  username: String,
  onUsernameChange: (String) -> Unit,
  password: String,
  onPasswordChange: (String) -> Unit,
  passwordVisible: Boolean,
  onTogglePassword: () -> Unit,
  selectedClass: Int,
  onClassChange: (Int) -> Unit,
  loginError: String?,
  onSubmit: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val focusManager = LocalFocusManager.current
  var classMenuExpanded by rememberSaveable { mutableStateOf(false) }

  Card(
    modifier = modifier,
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "Portal Sign In",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Choose your role, class (Balvatika to Class 8), and enter your school credentials.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // Role Selector (2x2 grid)
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Select Role",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          RoleTile(
            role = UserRole.STUDENT,
            icon = Icons.Filled.School,
            selected = selectedRole == UserRole.STUDENT,
            onClick = { onRoleChange(UserRole.STUDENT) },
            modifier = Modifier.weight(1f).testTag("role_student"),
          )
          RoleTile(
            role = UserRole.PARENT,
            icon = Icons.Filled.FamilyRestroom,
            selected = selectedRole == UserRole.PARENT,
            onClick = { onRoleChange(UserRole.PARENT) },
            modifier = Modifier.weight(1f).testTag("role_parent"),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          RoleTile(
            role = UserRole.TEACHER,
            icon = Icons.Filled.Badge,
            selected = selectedRole == UserRole.TEACHER,
            onClick = { onRoleChange(UserRole.TEACHER) },
            modifier = Modifier.weight(1f).testTag("role_teacher"),
          )
          RoleTile(
            role = UserRole.ADMIN,
            icon = Icons.Filled.AdminPanelSettings,
            selected = selectedRole == UserRole.ADMIN,
            onClick = { onRoleChange(UserRole.ADMIN) },
            modifier = Modifier.weight(1f).testTag("role_admin"),
          )
        }
      }

      // Username Input
      OutlinedTextField(
        value = username,
        onValueChange = onUsernameChange,
        label = { Text("Username (e.g., Jenish, Aarav, Ms. Patel)") },
        leadingIcon = { Icon(imageVector = Icons.Filled.Person, contentDescription = null) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("username_input"),
      )

      // Quick-fill username chips
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        listOf("Jenish", "Aarav", "Ms. Patel").forEach { suggestion ->
          FilterChip(
            selected = username == suggestion,
            onClick = { onUsernameChange(suggestion) },
            label = { Text(suggestion, style = MaterialTheme.typography.labelMedium) },
          )
        }
      }

      // Password Input (Strictly JENISH)
      OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text("Password") },
        placeholder = { Text("Enter school password") },
        leadingIcon = { Icon(imageVector = Icons.Filled.Lock, contentDescription = null) },
        trailingIcon = {
          IconButton(
            onClick = onTogglePassword,
            modifier = Modifier.testTag("toggle_password_visibility"),
          ) {
            Icon(
              imageVector =
                if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
              contentDescription = if (passwordVisible) "Hide password" else "Show password",
            )
          }
        },
        visualTransformation =
          if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        keyboardOptions =
          KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions =
          KeyboardActions(
            onDone = {
              focusManager.clearFocus()
              onSubmit()
            }
          ),
        isError = loginError?.contains("password", ignoreCase = true) == true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("password_input"),
      )

      // Mandatory Class Selection Dropdown (Balvatika & Classes 1 to 8)
      ExposedDropdownMenuBox(
        expanded = classMenuExpanded,
        onExpandedChange = { classMenuExpanded = !classMenuExpanded },
      ) {
        OutlinedTextField(
          value = SchoolConstants.classDisplayName(selectedClass),
          onValueChange = {},
          readOnly = true,
          label = { Text("Select Class (Balvatika to Class 8)") },
          leadingIcon = { Icon(imageVector = Icons.Filled.Class, contentDescription = null) },
          trailingIcon = {
            ExposedDropdownMenuDefaults.TrailingIcon(expanded = classMenuExpanded)
          },
          shape = RoundedCornerShape(14.dp),
          modifier =
            Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
              .fillMaxWidth()
              .testTag("class_dropdown"),
        )
        ExposedDropdownMenu(
          expanded = classMenuExpanded,
          onDismissRequest = { classMenuExpanded = false },
        ) {
          SchoolConstants.CLASSES.forEach { classNum ->
            DropdownMenuItem(
              text = { Text(SchoolConstants.classDisplayName(classNum)) },
              onClick = {
                onClassChange(classNum)
                classMenuExpanded = false
              },
              modifier = Modifier.testTag("class_option_$classNum"),
            )
          }
        }
      }

      if (selectedRole == UserRole.ADMIN) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
        ) {
          Text(
            text =
              "School Admin/Management mode allows viewing all classes (Balvatika & Class 1 to 8) or filtering by a specific class.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      AnimatedVisibility(visible = loginError != null) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = StatusColors.DangerBg,
          border = BorderStroke(1.dp, StatusColors.Danger.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth().testTag("login_error_banner"),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.ErrorOutline,
              contentDescription = null,
              tint = StatusColors.Danger,
            )
            Text(
              text = loginError.orEmpty(),
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              color = StatusColors.Danger,
            )
          }
        }
      }

      Button(
        onClick = {
          focusManager.clearFocus()
          onSubmit()
        },
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("login_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Login,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Enter ${selectedRole.shortLabel} Portal",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun RoleTile(
  role: UserRole,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    modifier = modifier.height(58.dp),
    shape = RoundedCornerShape(14.dp),
    color =
      if (selected) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border =
      BorderStroke(
        width = if (selected) 1.5.dp else 1.dp,
        color =
          if (selected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = role.displayName,
        tint =
          if (selected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = role.displayName,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color =
          if (selected) MaterialTheme.colorScheme.onPrimaryContainer
          else MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
      )
    }
  }
}
