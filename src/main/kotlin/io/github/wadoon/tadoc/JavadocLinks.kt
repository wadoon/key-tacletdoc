package io.github.wadoon.tadoc

import de.uka.ilkd.key.logic.op.AbstractTermTransformer
import de.uka.ilkd.key.nparser.varexp.AbstractTacletBuilderCommand
import de.uka.ilkd.key.nparser.varexp.TacletBuilderManipulators
import java.io.File
import java.lang.reflect.Modifier

/** Resolves documented entries to implementing KeY classes and javadoc.io URLs. */
object JavadocLinks {
    private const val BASE = "https://javadoc.io/doc/org.key-project/key.core/3.0.0/"

    fun urlForClass(className: String): String = BASE + className.replace('.', '/') + ".html"

    /** varcond name (e.g. `\containsAssignment`) → implementing class name. */
    val varconds: Map<String, String> by lazy { buildVarcondMap() }

    /** term meta-construct name (e.g. `#add`) → implementing class name. */
    val metaConstructs: Map<String, String> by lazy { buildMetaConstructMap() }

    /** Normalized code transformer name (lowercase, without `#`) → implementing class. */
    private val transformers: Map<String, String> by lazy { buildTransformerMap() }

    fun transformerUrl(name: String): String? =
        transformers[name.removePrefix("#").lowercase()]?.let(::urlForClass)

    private val argumentTypeConstants: Set<String> by lazy {
        runCatching {
            Class.forName("de.uka.ilkd.key.nparser.varexp.ArgumentType")
                .enumConstants
                ?.map { (it as Enum<*>).name }
                ?.toSet()
        }.getOrNull() ?: emptySet()
    }

    /** Class Javadoc page, anchored at a matching constructor when one exists. */
    fun constructorUrl(className: String, paramTypes: List<String>): String {
        val base = urlForClass(className)
        if (paramTypes.isEmpty()) return base
        val cls = runCatching { Class.forName(className, false, JavadocLinks::class.java.classLoader) }.getOrNull()
            ?: return base
        val matches = cls.declaredConstructors.any { c -> c.parameterTypes.map { it.name } == paramTypes }
        return if (matches) "$base#%3Cinit%3E(${paramTypes.joinToString(",")})" else base
    }

    /** Javadoc URL for a varcond signature (constructor matching by argument kinds). */
    fun varcondSignatureUrl(name: String, signature: KeySignature): String? {
        val className = varconds[name] ?: return null
        val base = urlForClass(className)
        val cls = runCatching { Class.forName(className, false, JavadocLinks::class.java.classLoader) }.getOrNull()
            ?: return base
        val kinds =
            signature.parameters
                .filter { it.type.isNotBlank() }
                .map { argumentKind(it.type) }
        if (kinds.any { it == null }) return base
        val ctor =
            cls.declaredConstructors.firstOrNull { c ->
                val types = c.parameterTypes
                val boolFirst = signature.negated
                fun check(withBool: Boolean): Boolean {
                    if (types.size != kinds.size + (if (withBool) 1 else 0)) return false
                    if (withBool && types.last() != java.lang.Boolean.TYPE) return false
                    return kinds.withIndex().all { (i, k) -> k!!.invoke(types[i]) }
                }
                if (boolFirst) check(true) || check(false) else check(false) || check(true)
            } ?: return base
        val pts = ctor.parameterTypes.map { it.name }
        return if (pts.isEmpty()) base else "$base#%3Cinit%3E(${pts.joinToString(",")})"
    }

    private fun argumentKind(type: String): ((Class<*>) -> Boolean)? =
        when (type) {
            "VARIABLE" -> { c -> c.simpleName.contains("Variable") || c.simpleName.contains("SchemaVariable") || c.simpleName.contains("ProgramSV") }
            "TYPE_RESOLVER" -> { c -> c.simpleName == "TypeResolver" }
            "SORT" -> { c -> c.simpleName == "Sort" }
            "TERM" -> { c -> c.simpleName in setOf("JTerm", "Term") }
            "JAVA_TYPE" -> { c -> c.simpleName == "KeYJavaType" }
            "STRING" -> { c -> c.name == "java.lang.String" }
            else -> null
        }

    /** Javadoc URL for a code transformer signature. */
    fun transformerSignatureUrl(name: String, signature: KeySignature): String? {
        val className = transformers[name.removePrefix("#").lowercase()] ?: return null
        val pt = signature.parameters.filter { it.type.isNotBlank() }.map { it.type }
        return constructorUrl(className, pt)
    }

    /** Javadoc URL for a signature parameter type, when hosted on javadoc.io for key.core 3.0.0. */
    fun typeUrl(typeName: String): String? {
        if ('.' !in typeName) {
            return if (typeName in argumentTypeConstants) {
                urlForClass("de.uka.ilkd.key.nparser.varexp.ArgumentType") + "#$typeName"
            } else {
                null
            }
        }
        val clazz = runCatching { Class.forName(typeName, false, JavadocLinks::class.java.classLoader) }.getOrNull() ?: return null
        val jar = clazz.protectionDomain?.codeSource?.location?.path?.let { File(it).name } ?: return null
        return if (jar.startsWith("key.core-")) urlForClass(typeName) else null
    }

    private fun buildVarcondMap(): Map<String, String> {
        val triggerField =
            AbstractTacletBuilderCommand::class.java.getDeclaredField("triggerName").apply { isAccessible = true }
        val result = mutableMapOf<String, String>()
        for (builder in TacletBuilderManipulators.getConditionBuilders()) {
            val raw = triggerField.get(builder) as? String ?: continue
            val name = if (raw.startsWith("\\")) raw else "\\$raw"
            val cls = conditionClass(builder) ?: continue
            result.putIfAbsent(name, cls)
        }
        return result
    }

    private fun conditionClass(builder: Any): String? {
        val cls = builder.javaClass
        if (cls.name == "de.uka.ilkd.key.nparser.varexp.ConstructorBasedBuilder") {
            val f = cls.getDeclaredField("clazz").apply { isAccessible = true }
            return (f.get(builder) as Class<*>).name
        }
        for (m in cls.declaredMethods) {
            if (m.name == "build" && !Modifier.isAbstract(m.modifiers)) {
                val rt = m.returnType
                if (!rt.isInterface && !Modifier.isAbstract(rt.modifiers) && rt.name.contains(".conditions.")) {
                    return rt.name
                }
            }
        }
        val resource = cls.name.replace('.', '/') + ".class"
        val bytes =
            cls.classLoader.getResourceAsStream(resource)?.use { it.readBytes().toString(Charsets.ISO_8859_1) }
                ?: return null
        return Regex("de/uka/ilkd/key/rule/conditions/([A-Za-z0-9]+)")
            .findAll(bytes)
            .map { "de.uka.ilkd.key.rule.conditions." + it.groupValues[1] }
            .firstOrNull { cname ->
                runCatching { Class.forName(cname, false, cls.classLoader) }.getOrNull()?.let { c ->
                    !c.isInterface && !Modifier.isAbstract(c.modifiers) &&
                        (c.simpleName.endsWith("Condition") || c.simpleName.endsWith("InStrictFp") || c.simpleName == "DifferentFields")
                } == true
            }
    }

    private val transformerAliases =
        mapOf(
            "lengthreference" to "ArrayLength",
            "arraypostdeclaration" to "ArrayPostDecl",
            "wellformedcond" to "CreateWellformedCond",
            "enhancedforelim" to "EnhancedForElimination",
            "evaluatearguments" to "EvaluateArgs",
            "expandqueries" to "ExpandQueriesMetaConstruct",
            "introatpredefs" to "IntroAtPreDefsOp",
            "resolvemultiplevardecl" to "MultipleVarDecl",
            "observerequality" to "ObserverEqualityMetaConstruct",
            "eq" to "MetaEqual",
        )

    private fun buildTransformerMap(): Map<String, String> {
        val packages =
            listOf(
                "de.uka.ilkd.key.rule.metaconstruct",
                "de.uka.ilkd.key.rule.metaconstruct.arith",
            )
        val result = mutableMapOf<String, String>()
        for (pkg in packages) {
            val className = pkg.substringAfterLast('.')
            for (simple in classNamesInPackage(pkg)) {
                val full = "$pkg.$simple"
                val clazz = runCatching { Class.forName(full, false, JavadocLinks::class.java.classLoader) }.getOrNull() ?: continue
                if (clazz.isInterface || Modifier.isAbstract(clazz.modifiers)) continue
                val isProgramTransformer =
                    de.uka.ilkd.key.rule.metaconstruct.ProgramTransformer::class.java.isAssignableFrom(clazz)
                val isTermTransformer = AbstractTermTransformer::class.java.isAssignableFrom(clazz)
                if (!isProgramTransformer && !isTermTransformer) continue
                val base = simple.removePrefix("Meta")
                for (key in listOf(simple.lowercase(), base.lowercase())) {
                    result.putIfAbsent(key, full)
                }
                for ((alias, target) in transformerAliases) {
                    if (target == simple) result[alias] = full
                }
            }
        }
        return result
    }

    private fun classNamesInPackage(pkg: String): Set<String> {
        val prefix = pkg.replace('.', '/') + "/"
        val names = LinkedHashSet<String>()
        for (entry in System.getProperty("java.class.path", ".").split(File.pathSeparator)) {
            if (entry.isBlank()) continue
            val f = File(entry)
            when {
                f.isFile && entry.endsWith(".jar") -> {
                    java.util.zip.ZipFile(f).use { zip ->
                        zip.entries().asSequence()
                            .map { it.name }
                            .filter { it.startsWith(prefix) && it.endsWith(".class") && !it.contains('$') }
                            .forEach { names += it.removePrefix(prefix).removeSuffix(".class") }
                    }
                }
                f.isDirectory -> {
                    val dir = File(f, prefix)
                    dir.listFiles { c -> c.isFile && c.name.endsWith(".class") && !c.name.contains('$') }
                        ?.forEach { names += it.name.removeSuffix(".class") }
                }
            }
        }
        return names
    }

    private fun buildMetaConstructMap(): Map<String, String> {
        val pkg = "de.uka.ilkd.key.rule.metaconstruct.arith"
        val result = mutableMapOf<String, String>()
        for (simple in classNamesInPackage(pkg)) {
            val clazz =
                runCatching { Class.forName("$pkg.$simple", false, JavadocLinks::class.java.classLoader) }
                    .getOrNull() ?: continue
            if (clazz.isInterface || Modifier.isAbstract(clazz.modifiers)) continue
            if (!AbstractTermTransformer::class.java.isAssignableFrom(clazz)) continue
            val base = simple.removePrefix("Meta")
            val candidates =
                if (simple == "MetaEqual") listOf("eq")
                else listOf(base.replaceFirstChar { it.lowercase() }, base)
            for (cand in candidates) {
                if ("#$cand" in termMetaConstructNames && "#$cand" !in result) {
                    result["#$cand"] = "$pkg.$simple"
                }
            }
        }
        return result
    }
}
