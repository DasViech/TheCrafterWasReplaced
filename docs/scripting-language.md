# Scripting Language Documentation

## 1. Introduction

TheCrafterWasReplaced features a custom scripting language that allows players to program drones and automate tasks in Minecraft.

The language is inspired by Python and scripts are written in `.drone` files.

Scripts are executed by the drone in Minecraft. A player can select a script through the drone's interface and start its execution.

This documentation describes the syntax, data types, available functions and limitations of the scripting language.

## 2. Syntax

### Indentation

Indentation is used to define code blocks, such as the body of loops and conditional statements.

- Indentation can use spaces or tabs.
- Each space counts as one indentation unit.
- Each tab is treated as four spaces.
- Indentation levels must be multiples of four spaces.
- When leaving a code block, indentation must return to a previously used indentation level.
- Invalid indentation results in a lexer error.

Example:

```
if True:
    print("Level 1")
    if True:
        print("Level 2")
    print("Level 1")

print("Level 0")
```

Tabs can also be used instead of spaces:

```
if True:
  print("Level 1")
```

### Comments

Comments start with `#` and continue until the end of the line.

Comments are ignored during script execution and can be used to explain code.

Example:

```
# This is a comment
print("Hello World")

print("Hello") # This is also a comment
```

### Identifiers

Identifiers are used to name variables and functions.

The following rules apply:

- An identifier must start with a letter or an underscore (`_`).
- Subsequent characters may contain letters, digits and underscores.
- Identifiers are case-sensitive.
- Reserved keywords cannot be used as regular identifiers.

Examples:

```
my_variable = 10
_drone = 20
drone1 = 30
MyVariable = 40
```

### Identifiers

Identifiers are used to name variables and functions.

The following rules apply:

- An identifier must start with a letter or an underscore (`_`).
- Subsequent characters may contain letters, digits and underscores.
- Identifiers are case-sensitive.
- Reserved keywords cannot be used as regular identifiers.

**Reserved Keywords**

The following keywords have special meanings and cannot be used as regular identifiers:

| Category | Keywords |
|---|---|
| Conditional statements | `if`, `else` |
| Loops | `for`, `while`, `in` |
| Loop control | `break`, `continue` |
| Boolean values | `True`, `False` |
| Logical operators | `and`, `or`, `not` |

Examples:

```
my_variable = 10
_drone = 20
drone1 = 30
MyVariable = 40
```

## 3. Data Types

The scripting language currently supports four basic data types: integers, floats, strings and booleans.

### Integers

Integers are whole numbers without decimal places.

```
age = 25
temperature = -5
```

### Floats

Floats are numbers with decimal places. A decimal point (`.`) is used to separate the integer and fractional parts.

```
pi = 3.14
speed = 1.5
```

A float must contain digits both before and after the decimal point.

### Strings

Strings are used to represent text. They can be enclosed in either single (`'`) or double (`"`) quotes.

```
name = "Drone"
message = 'Hello World'
```

Strings cannot contain newline characters.

### Booleans

Booleans represent logical values and can only be `True` or `False`.

```
is_ready = True
is_finished = False
```

## 4. Variables
## 5. Operators
## 6. Control Flow
## 7. Built-in Functions
## 8. Drone Functions
## 9. Known Limitations and Missing Features
