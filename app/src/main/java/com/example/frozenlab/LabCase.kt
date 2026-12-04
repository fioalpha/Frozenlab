package com.example.frozenlab

/** Um botão do lab: o texto mostrado e o que ele faz ao ser tocado (sempre no main thread). */
class LabCase(val label: String, val action: () -> Unit)
