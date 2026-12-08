package demo;

// create(Todo) 를 부르는 곳이 많다 {
/* public Todo create(Todo t) { */
public class TodoService {
  private final String hint = "create(x) {";
  void prepare() {
    repo.create(todo);
    Todo t = create(req, () -> {
    });
  }

  public Todo create(TodoRequest req) {
    if (req == null) {
      throw new IllegalArgumentException("}");
    }
    char c = '}';
    return repo.save(req);
  }

  public void remove(long id)
      throws IOException
  {
    repo.delete(id);
  }

  static class Audit {
    void log(String message) {
      System.out.println(message);
    }
  }
}
