package ohheck.util;
import java.util.List;
import java.util.stream.Stream;
class Probe {
	List<String> direct(Stream<String> s) { return s.toList(); }
}
