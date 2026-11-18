package io.github.gianpamx.koko.domain

/** Makes unique ids for new entities. Implemented outside the domain; tests use a fake. */
fun interface IdGenerator {
  fun newId(): String
}
