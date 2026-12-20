package ar.edu.itba.paw.services;

import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.itba.paw.model.Role;
import ar.edu.itba.paw.model.User;
import ar.edu.itba.paw.model.dto.PageDTO;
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
    public Set<Role> findByUser(final long userId) {
        return roleDao.findByUser(userId);
    }

    @Transactional
    @Override
    public void assign(final User user, final Role role) {
        roleDao.assign(user, role);
    }

    @Transactional
    @Override
    public void remove(long userId, Role role) {
        roleDao.remove(userId, role);
    }

    @Transactional(readOnly = true)
    @Override
    public PageDTO<Long> findUserIdsByRole(final Role role, final int page, final int pageSize) {
        return roleDao.findUserIdsByRole(role, page, pageSize);
    }
}
