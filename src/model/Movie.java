package model;
public class Movie {
    private int movieId; private String title; private String genre; private int duration;
    private String director; private String posterPath; private String description; private boolean active = true;
    public int getMovieId() { return movieId; }
    public void setMovieId(int v) { movieId = v; }
    public String getTitle() { return title; }
    public void setTitle(String v) { title = v; }
    public String getGenre() { return genre; }
    public void setGenre(String v) { genre = v; }
    public int getDuration() { return duration; }
    public void setDuration(int v) { duration = v; }
    public String getDirector() { return director; }
    public void setDirector(String v) { director = v; }
    public String getPosterPath() { return posterPath; }
    public void setPosterPath(String v) { posterPath = v; }
    public String getDescription() { return description; }
    public void setDescription(String v) { description = v; }
    public boolean isActive() { return active; }
    public void setActive(boolean v) { active = v; }
}
