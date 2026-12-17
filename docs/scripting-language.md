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


## 3. Data Types
## 4. Variables
## 5. Operators
## 6. Control Flow
## 7. Built-in Functions
## 8. Drone Functions
## 9. Known Limitations and Missing Features
