package com.example.frozenlab

/** Nó minúsculo: o exercício 7 quer MILHÕES de objetos vivos, não poucos objetos grandes. */
class LeakNode(val id: Int, val next: LeakNode?)

/** "Cache" singleton sem limite, que nunca é esvaziado: um leak clássico (exercício 7). */
object LeakyCache {
    val chunks = ArrayList<Array<Any?>>()
}
