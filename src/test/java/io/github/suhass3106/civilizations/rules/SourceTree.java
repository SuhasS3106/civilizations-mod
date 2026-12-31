package io.github.suhass3106.civilizations.rules;

import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.LiteralTree;
import com.sun.source.tree.MemberReferenceTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreeScanner;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

final class SourceTree {
	static final Path MAIN = Path.of("src/main/java");
	static final Path CLIENT = Path.of("src/client/java");
	private static final String ROOT_PACKAGE = "/civilizations/";
	private static final JavaCompiler COMPILER = ToolProvider.getSystemJavaCompiler();

	record Method(String owner, String name, String shape, int nodes) {
	}

	record SourceFile(String owner, CompilationUnitTree unit) {
	}

	private SourceTree() {
	}

	static List<Method> methods(Path... roots) {
		return files(roots).stream().flatMap(file -> methods(file).stream()).toList();
	}

	static List<Method> methods(String fileName, String source) {
		return methods(file(fileName, source));
	}

	static SourceFile file(String fileName, String source) {
		JavaFileObject text = new SimpleJavaFileObject(URI.create("string:///" + fileName), JavaFileObject.Kind.SOURCE) {
			@Override
			public CharSequence getCharContent(boolean ignoreEncodingErrors) {
				return source;
			}
		};
		return parse(null, List.of(text)).getFirst();
	}

	static List<SourceFile> files(Path... roots) {
		List<Path> sources = Stream.of(roots).flatMap(SourceTree::javaFiles).toList();
		try (StandardJavaFileManager manager = COMPILER.getStandardFileManager(null, null, null)) {
			return parse(manager, manager.getJavaFileObjectsFromPaths(sources));
		} catch (IOException broken) {
			throw new UncheckedIOException(broken);
		}
	}

	private static Stream<Path> javaFiles(Path root) {
		try (Stream<Path> files = Files.walk(root)) {
			return files.filter(file -> file.toString().endsWith(".java")).sorted().toList().stream();
		} catch (IOException broken) {
			throw new UncheckedIOException(broken);
		}
	}

	private static List<SourceFile> parse(StandardJavaFileManager manager, Iterable<? extends JavaFileObject> sources) {
		JavacTask task = (JavacTask) COMPILER.getTask(null, manager, problem -> { }, List.of("-proc:none"), null, sources);
		try {
			return StreamSupport.stream(task.parse().spliterator(), false)
				.map(unit -> new SourceFile(owner(unit), unit)).toList();
		} catch (IOException broken) {
			throw new UncheckedIOException(broken);
		}
	}

	private static String owner(CompilationUnitTree unit) {
		String path = unit.getSourceFile().toUri().getPath();
		int root = path.indexOf(ROOT_PACKAGE, path.indexOf("/java/") + 1);
		String owner = root < 0 ? path.substring(1) : path.substring(root + ROOT_PACKAGE.length());
		return owner.substring(0, owner.length() - ".java".length());
	}

	private static List<Method> methods(SourceFile file) {
		List<Method> methods = new ArrayList<>();
		new TreeScanner<Void, Void>() {
			@Override
			public Void visitMethod(MethodTree method, Void none) {
				if (method.getBody() != null && method.getReturnType() != null && !isOverride(method)) {
					Shape shape = new Shape(method);
					methods.add(new Method(file.owner(), method.getName().toString(), shape.text.toString(), shape.nodes));
				}
				return super.visitMethod(method, none);
			}
		}.scan(file.unit(), null);
		return methods;
	}

	private static boolean isOverride(MethodTree method) {
		return method.getModifiers().getAnnotations().stream()
			.anyMatch(annotation -> annotation.getAnnotationType().toString().equals("Override"));
	}

	private static final class Shape extends TreeScanner<Void, Void> {
		private final StringBuilder text = new StringBuilder();
		private final Map<String, String> locals = new HashMap<>();
		private int nodes;

		private Shape(MethodTree method) {
			for (VariableTree parameter : method.getParameters()) {
				rename(parameter);
				text.append(parameter.getType()).append(',');
			}
			scan(method.getBody(), null);
		}

		private String rename(VariableTree variable) {
			String name = "v" + locals.size();
			locals.put(variable.getName().toString(), name);
			return name;
		}

		@Override
		public Void scan(Tree tree, Void none) {
			if (tree != null) {
				nodes++;
				text.append('(').append(tree.getKind()).append(' ');
				super.scan(tree, none);
				text.append(')');
			}
			return null;
		}

		@Override
		public Void visitVariable(VariableTree variable, Void none) {
			text.append(rename(variable));
			return super.visitVariable(variable, none);
		}

		@Override
		public Void visitIdentifier(IdentifierTree identifier, Void none) {
			String name = identifier.getName().toString();
			text.append(locals.getOrDefault(name, name));
			return null;
		}

		@Override
		public Void visitMemberSelect(MemberSelectTree select, Void none) {
			text.append('.').append(select.getIdentifier());
			return super.visitMemberSelect(select, none);
		}

		@Override
		public Void visitMemberReference(MemberReferenceTree reference, Void none) {
			text.append("::").append(reference.getName());
			return super.visitMemberReference(reference, none);
		}

		@Override
		public Void visitLiteral(LiteralTree literal, Void none) {
			text.append(literal.getValue());
			return null;
		}
	}
}
