package org.smakosz.logo_lsp.logo

enum class Primitive(val arity: Int?, val docstring: String) {
    Make(2, "Assigns a value to a variable.\n\nUsage:\n```\nMAKE \"varname value\n```"),
    LocalMake(2, "Creates a local variable and assigns it a value.\n\nUsage:\n```\nLOCALMAKE \"varname value\n```"),
    Local(1, "Declares a local variable.\n\nUsage:\n```\nLOCAL \"varname\n```"),
    Show(1, "Prints a value to the output.\n\nUsage:\n```\nSHOW value\n```"),
    Name(2, "Assigns a value to a variable (alternative syntax).\n\nUsage:\n```\nNAME value \"varname\n```"),
    To(null, "Defines a new procedure.\n\nUsage:\n```\nTO procedurename :parameters... statements END\n```"),
    Define(2, "Defines a procedure from a list.\n\nUsage:\n```\nDEFINE \"procname [[params] [body]]\n```"),
    Forward(1, "Moves the turtle forward by the specified distance.\n\nUsage:\n```\nFORWARD distance\n```"),
    Fd(
        1,
        "Shorthand for FORWARD. Moves the turtle forward by the specified distance.\n\nUsage:\n```\nFD distance\n```"
    ),
    Back(1, "Moves the turtle backward by the specified distance.\n\nUsage:\n```\nBACK distance\n```"),
    Bk(1, "Shorthand for BACK. Moves the turtle backward by the specified distance.\n\nUsage:\n```\nBK distance\n```"),
    Left(1, "Turns the turtle left by the specified angle in degrees.\n\nUsage:\n```\nLEFT angle\n```"),
    Lt(1, "Shorthand for LEFT. Turns the turtle left by the specified angle in degrees.\n\nUsage:\n```\nLT angle\n```"),
    Right(1, "Turns the turtle right by the specified angle in degrees.\n\nUsage:\n```\nRIGHT angle\n```"),
    Rt(
        1,
        "Shorthand for RIGHT. Turns the turtle right by the specified angle in degrees.\n\nUsage:\n```\nRT angle\n```"
    ),
    Home(0, "Returns the turtle to the center position (0,0) and heading 0.\n\nUsage:\n```\nHOME\n```"),
    Setx(1, "Sets the turtle's x-coordinate.\n\nUsage:\n```\nSETX value\n```"),
    Sety(1, "Sets the turtle's y-coordinate.\n\nUsage:\n```\nSETY value\n```"),
    Setxy(2, "Sets the turtle's position to the specified coordinates.\n\nUsage:\n```\nSETXY x y\n```"),
    Set(2, "Sets the turtle's position to the specified coordinates.\n\nUsage:\n```\nSET pos [x y]\n```"),
    Setheading(1, "Sets the turtle's heading to the specified angle in degrees.\n\nUsage:\n```\nSETHEADING angle\n```"),
    Seth(
        1,
        "Shorthand for SETHEADING. Sets the turtle's heading to the specified angle.\n\nUsage:\n```\nSETH angle\n```"
    ),
    Arc(2, "Draws an arc with the specified angle and radius.\n\nUsage:\n```\nARC angle radius\n```"),
    Ellipse(2, "Draws an ellipse with the specified width and height.\n\nUsage:\n```\nELLIPSE width height\n```"),
    Pos(0, "Returns the turtle's current position as a list [x y].\n\nUsage:\n```\nPOS\n```"),
    Xcor(0, "Returns the turtle's current x-coordinate.\n\nUsage:\n```\nXCOR\n```"),
    Ycor(0, "Returns the turtle's current y-coordinate.\n\nUsage:\n```\nYCOR\n```"),
    Heading(0, "Returns the turtle's current heading in degrees.\n\nUsage:\n```\nHEADING\n```"),
    Towards(1, "Returns the angle from the turtle to a specified position.\n\nUsage:\n```\nTOWARDS [x y]\n```"),
    Showturtle(0, "Makes the turtle visible.\n\nUsage:\n```\nSHOWTURTLE\n```"),
    St(0, "Shorthand for SHOWTURTLE. Makes the turtle visible.\n\nUsage:\n```\nST\n```"),
    HideTurtle(0, "Makes the turtle invisible.\n\nUsage:\n```\nHIDETURTLE\n```"),
    Ht(0, "Shorthand for HIDETURTLE. Makes the turtle invisible.\n\nUsage:\n```\nHT\n```"),
    Clean(0, "Clears the drawing without moving the turtle.\n\nUsage:\n```\nCLEAN\n```"),
    ClearScreen(0, "Clears the screen and returns the turtle to home position.\n\nUsage:\n```\nCLEARSCREEN\n```"),
    Cs(0, "Shorthand for CLEARSCREEN. Clears the screen and returns turtle to home.\n\nUsage:\n```\nCS\n```"),
    Fill(0, "Fills the enclosed area with the current color.\n\nUsage:\n```\nFILL\n```"),
    Filled(2, "Executes commands and fills the resulting shape.\n\nUsage:\n```\nFILLED color [commands]\n```"),
    Label(1, "Draws text at the turtle's current position.\n\nUsage:\n```\nLABEL \"text\n```"),
    SetLabelHeight(1, "Sets the height of text labels.\n\nUsage:\n```\nSETLABELHEIGHT size\n```"),
    Wrap(0, "Sets wrap mode where turtle wraps around screen edges.\n\nUsage:\n```\nWRAP\n```"),
    Window(0, "Sets window mode where turtle can move beyond screen edges.\n\nUsage:\n```\nWINDOW\n```"),
    Fence(0, "Sets fence mode where turtle stops at screen edges.\n\nUsage:\n```\nFENCE\n```"),
    `Shown?`(0, "Returns true if the turtle is visible, false otherwise.\n\nUsage:\n```\nSHOWN?\n```"),
    Shownp(0, "Predicate form. Returns true if the turtle is visible.\n\nUsage:\n```\nSHOWNP\n```"),
    LabelSize(0, "Returns the current label height.\n\nUsage:\n```\nLABELSIZE\n```"),
    PenDown(0, "Puts the pen down so the turtle draws when moving.\n\nUsage:\n```\nPENDOWN\n```"),
    Pd(0, "Shorthand for PENDOWN. Puts the pen down.\n\nUsage:\n```\nPD\n```"),
    PenUp(0, "Lifts the pen up so the turtle doesn't draw when moving.\n\nUsage:\n```\nPENUP\n```"),
    Pu(0, "Shorthand for PENUP. Lifts the pen up.\n\nUsage:\n```\nPU\n```"),
    SetColor(1, "Sets the pen and fill color.\n\nUsage:\n```\nSETCOLOR color\n```"),
    SetPenColor(1, "Sets the pen color.\n\nUsage:\n```\nSETPENCOLOR color\n```"),
    SetWidth(1, "Sets the pen width.\n\nUsage:\n```\nSETWIDTH width\n```"),
    SetPenSize(1, "Sets the pen size.\n\nUsage:\n```\nSETPENSIZE size\n```"),
    ChangeShape(1, "Changes the turtle's shape.\n\nUsage:\n```\nCHANGESHAPE shapename\n```"),
    Chs(1, "Shorthand for CHANGESHAPE. Changes the turtle's shape.\n\nUsage:\n```\nCHS shapename\n```"),
    `PenDown?`(0, "Returns true if the pen is down, false otherwise.\n\nUsage:\n```\nPENDOWN?\n```"),
    PenDownp(0, "Predicate form. Returns true if the pen is down.\n\nUsage:\n```\nPENDOWNP\n```"),
    PenColor(0, "Returns the current pen color.\n\nUsage:\n```\nPENCOLOR\n```"),
    Pc(0, "Shorthand for PENCOLOR. Returns the current pen color.\n\nUsage:\n```\nPC\n```"),
    PenSize(0, "Returns the current pen size.\n\nUsage:\n```\nPENSIZE\n```"),
    Def(1, "Returns the definition of a procedure.\n\nUsage:\n```\nDEF \"procname\n```"),
    Thing(1, "Returns the value of a variable.\n\nUsage:\n```\nTHING \"varname\n```"),
    Repeat(2, "Repeats a command block a specified number of times.\n\nUsage:\n```\nREPEAT count [commands]\n```"),
    RepCount(0, "Returns the current iteration number inside a REPEAT loop.\n\nUsage:\n```\nREPCOUNT\n```"),
    For(2, "Executes commands with a loop variable.\n\nUsage:\n```\nFOR [var start end increment] [commands]\n```"),
    RepeatUntil(
        2,
        "Repeats commands until a condition becomes true.\n\nUsage:\n```\nREPEATUNTIL [commands] condition\n```"
    ),
    If(2, "Executes commands if condition is true.\n\nUsage:\n```\nIF condition [commands]\n```"),
    IfElse(
        3,
        "Executes first block if condition is true, otherwise second block.\n\nUsage:\n```\nIFELSE condition [true-commands] [false-commands]\n```"
    ),
    Test(1, "Evaluates a condition for use with IFTRUE/IFFALSE.\n\nUsage:\n```\nTEST condition\n```"),
    IfTrue(1, "Executes commands if the last TEST was true.\n\nUsage:\n```\nIFTRUE [commands]\n```"),
    IfFalse(1, "Executes commands if the last TEST was false.\n\nUsage:\n```\nIFFALSE [commands]\n```"),
    Wait(1, "Pauses execution for the specified number of time units.\n\nUsage:\n```\nWAIT duration\n```"),
    Bye(0, "Exits the Logo program.\n\nUsage:\n```\nBYE\n```"),
    DoTimes(2, "Repeats commands with a loop variable from 1 to count.\n\nUsage:\n```\nDOTIMES count [commands]\n```"),
    DoWhile(
        2,
        "Executes commands, then repeats while condition is true.\n\nUsage:\n```\nDO.WHILE [commands] condition\n```"
    ),
    While(2, "Repeats commands while condition is true.\n\nUsage:\n```\nWHILE condition [commands]\n```"),
    DoUntil(
        2,
        "Executes commands, then repeats until condition is true.\n\nUsage:\n```\nDO.UNTIL [commands] condition\n```"
    ),
    Until(2, "Repeats commands until condition is true.\n\nUsage:\n```\nUNTIL condition [commands]\n```"),
    List(2, "Creates a list from two values.\n\nUsage:\n```\nLIST value1 value2\n```"),
    First(1, "Returns the first element of a list or word.\n\nUsage:\n```\nFIRST list\n```"),
    ButFirst(1, "Returns all but the first element of a list or word.\n\nUsage:\n```\nBUTFIRST list\n```"),
    Last(1, "Returns the last element of a list or word.\n\nUsage:\n```\nLAST list\n```"),
    ButLast(1, "Returns all but the last element of a list or word.\n\nUsage:\n```\nBUTLAST list\n```"),
    Item(2, "Returns the element at the specified index in a list.\n\nUsage:\n```\nITEM index list\n```"),
    Pick(2, "Returns a random element from a list.\n\nUsage:\n```\nPICK list\n```"),
    Sum(2, "Returns the sum of two numbers.\n\nUsage:\n```\nSUM num1 num2\n```"),
    Minus(2, "Returns the difference of two numbers.\n\nUsage:\n```\nMINUS num1 num2\n```"),
    Modulo(2, "Returns the remainder of dividing two numbers.\n\nUsage:\n```\nMODULO num1 num2\n```"),
    Random(1, "Returns a random number from 0 to n-1.\n\nUsage:\n```\nRANDOM n\n```"),
    Power(2, "Returns the first number raised to the power of the second.\n\nUsage:\n```\nPOWER base exponent\n```"),
    ReadWord(1, "Reads a word from input.\n\nUsage:\n```\nREADWORD\n```"),
    ReadList(1, "Reads a list from input.\n\nUsage:\n```\nREADLIST\n```"),
    Word(1, "Concatenates values into a single word.\n\nUsage:\n```\nWORD value1 value2\n```"),
    `Word?`(1, "Returns true if the value is a word.\n\nUsage:\n```\nWORD? value\n```"),
    Listp(1, "Predicate form. Returns true if the value is a list.\n\nUsage:\n```\nLISTP value\n```"),
    `List?`(1, "Returns true if the value is a list.\n\nUsage:\n```\nLIST? value\n```"),
    Arrayp(1, "Predicate form. Returns true if the value is an array.\n\nUsage:\n```\nARRAYP value\n```"),
    `Array?`(1, "Returns true if the value is an array.\n\nUsage:\n```\nARRAY? value\n```"),
    Numberp(1, "Predicate form. Returns true if the value is a number.\n\nUsage:\n```\nNUMBERP value\n```"),
    `Number?`(1, "Returns true if the value is a number.\n\nUsage:\n```\nNUMBER? value\n```"),
    Emptyp(1, "Predicate form. Returns true if the list or word is empty.\n\nUsage:\n```\nEMPTYP value\n```"),
    `Empty?`(1, "Returns true if the list or word is empty.\n\nUsage:\n```\nEMPTY? value\n```"),
    Equalp(2, "Predicate form. Returns true if two values are equal.\n\nUsage:\n```\nEQUALP value1 value2\n```"),
    `Equal?`(2, "Returns true if two values are equal.\n\nUsage:\n```\nEQUAL? value1 value2\n```"),
    NotEqualp(
        2,
        "Predicate form. Returns true if two values are not equal.\n\nUsage:\n```\nNOTEQUALP value1 value2\n```"
    ),
    `NotEqual?`(2, "Returns true if two values are not equal.\n\nUsage:\n```\nNOTEQUAL? value1 value2\n```"),
    Beforep(
        2,
        "Predicate form. Returns true if first value comes before second alphabetically.\n\nUsage:\n```\nBEFOREP value1 value2\n```"
    ),
    `Before?`(
        2,
        "Returns true if first value comes before second alphabetically.\n\nUsage:\n```\nBEFORE? value1 value2\n```"
    ),
    Substringp(
        2,
        "Predicate form. Returns true if first string is a substring of second.\n\nUsage:\n```\nSUBSTRINGP substring string\n```"
    ),
    `Substring?`(
        2,
        "Returns true if first string is a substring of second.\n\nUsage:\n```\nSUBSTRING? substring string\n```"
    ),
    Print(1, "Prints a value to the output.\n\nUsage:\n```\nPRINT value\n```"),
    Not(1, "Returns the logical negation of a boolean value.\n\nUsage:\n```\nNOT value\n```"),
    And(2, "Returns true if both values are true.\n\nUsage:\n```\nAND value1 value2\n```"),
    Or(2, "Returns true if either value is true.\n\nUsage:\n```\nOR value1 value2\n```"),
    Xor(2, "Returns true if exactly one value is true.\n\nUsage:\n```\nXOR value1 value2\n```"),
    Add(2, "Addition operator. Returns the sum of two numbers.\n\nUsage:\n```\nnum1 + num2\n```"),
    Sub(2, "Subtraction operator. Returns the difference of two numbers.\n\nUsage:\n```\nnum1 - num2\n```"),
    Mul(2, "Multiplication operator. Returns the product of two numbers.\n\nUsage:\n```\nnum1 * num2\n```"),
    Div(2, "Division operator. Returns the quotient of two numbers.\n\nUsage:\n```\nnum1 / num2\n```"),
    Mod(2, "Modulo operator. Returns the remainder of division.\n\nUsage:\n```\nnum1 % num2\n```"),
    Pow(2, "Power operator. Returns first number raised to second power.\n\nUsage:\n```\nnum1 ^ num2\n```"),
    Equal(2, "Equality operator. Returns true if two values are equal.\n\nUsage:\n```\nvalue1 = value2\n```"),
    Lte(2, "Less than operator. Returns true if first value is less than second.\n\nUsage:\n```\nnum1 < num2\n```"),
    Gt(
        2,
        "Greater than operator. Returns true if first value is greater than second.\n\nUsage:\n```\nnum1 > num2\n```"
    ),
    Leq(
        2,
        "Less than or equal operator. Returns true if first is less than or equal to second.\n\nUsage:\n```\nnum1 <= num2\n```"
    ),
    Geq(
        2,
        "Greater than or equal operator. Returns true if first is greater than or equal to second.\n\nUsage:\n```\nnum1 >= num2\n```"
    )
}

private val EXCLUDE = listOf(
    "Add", "Sub", "Mul", "Div", "Mod", "Pow", "Equal", "Lte", "Gt", "Leq", "Geq", "DoWhile", "DoUntil"
)
val PRIMITIVES = Primitive.entries
    .filter { it.name !in EXCLUDE }
    .associateBy { it.name.lowercase() }
    .toMutableMap()
    .apply {
        put("do.while", Primitive.DoWhile)
        put("do.until", Primitive.DoUntil)
    }
