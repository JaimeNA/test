package ar.edu.itba.paw.services;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.persistence.RoleDao;

@Service
public class RoleServiceImpl implements RoleService {

    private final RoleDao roleDao;

    @Autowired
    public RoleServiceImpl(final RoleDao roleDao) {
        this.roleDao = roleDao;
    }

    @Transactional(readOnly = true)
    @Override
    public List<String> findByUser(final long userId) {
        return roleDao.findByUser(userId);
    }

    @Transactional
    @Override
    public void assign(final long userId, final String roleName) {
        roleDao.assign(userId, roleName);
    }
}
